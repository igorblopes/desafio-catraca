package br.com.catraca.tickets.application;

import java.util.Objects;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.events.api.EventStatus;
import br.com.catraca.events.api.spi.OccupancyQuery;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.PurchaseService;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketView;
import br.com.catraca.tickets.api.spi.CardDecision;
import br.com.catraca.tickets.api.spi.CardPolicy;
import br.com.catraca.tickets.api.spi.PaymentScheduler;

/**
 * Núcleo único de compra (CAP-F03-001; INV-001, 002, 005, 008, 013; concurrency.md §4).
 *
 * <p><strong>Por que não há overselling.</strong> A linha {@code events(id)} é o ponto de
 * serialização (P1). Toda compra obtém {@code SELECT … FOR UPDATE} nela (P2) antes de contar as
 * ocupadas, e só então insere o ingresso, tudo na mesma transação em {@code READ COMMITTED} (P5).
 * Duas compras do mesmo evento não ficam entre a contagem e o INSERT ao mesmo tempo: a segunda
 * espera o commit (ou rollback) da primeira e, como em {@code READ COMMITTED} cada comando usa um
 * snapshot novo, a contagem feita depois do lock já enxerga o ingresso da primeira. A edição de
 * lotação e de preço (F02) e o cancelamento (F06) usam o mesmo lock exclusivo, e o worker de
 * pagamento usa o compartilhado (P3), então nenhum deles intercala com a decisão da compra.
 *
 * <p><strong>Fronteiras.</strong> O cartão é avaliado fora da transação (sem I/O). A transação T-01
 * contém lock, status, contagem, INSERT do ingresso e INSERT do job; nenhuma espera pelo gateway
 * acontece aqui: o atraso vira {@code payment_jobs.due_at}. Rejeição de negócio desfaz a transação
 * sem efeito; exceção técnica (lock timeout de 5 s, banco) desfaz e é propagada.
 */
@Service
class TicketPurchaseService implements PurchaseService {

    private static final Logger log = LoggerFactory.getLogger(TicketPurchaseService.class);
    /** Formato mínimo do e-mail do comprador do canal de parceiros (o adaptador da F04 valida antes). */
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final EventLocks locks;
    private final OccupancyQuery occupancy;
    private final TicketLifecycle lifecycle;
    private final CardPolicy cards;
    private final PaymentScheduler payments;
    private final TransactionTemplate tx;

    TicketPurchaseService(EventLocks locks, OccupancyQuery occupancy, TicketLifecycle lifecycle, CardPolicy cards,
            PaymentScheduler payments, PlatformTransactionManager transactions) {
        this.locks = locks;
        this.occupancy = occupancy;
        this.lifecycle = lifecycle;
        this.cards = cards;
        this.payments = payments;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public PurchaseResult purchase(PurchaseCommand command) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(command.channel(), "channel");
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            // O sucesso só pode ser devolvido depois do commit da própria compra.
            throw new IllegalStateException("PurchaseService.purchase não pode ser chamado dentro de outra transação");
        }
        requireOwner(command);

        // 1. Validação, fora da transação: nada é criado, nenhuma vaga é ocupada.
        if (command.channel() == Channel.PARTNER
                && (command.buyerEmail() == null || !EMAIL.matcher(command.buyerEmail()).matches())) {
            return rejected(command, new PurchaseResult.InvalidRequest("buyerEmail"), "invalid_buyer_email");
        }
        CardDecision decision = cards.evaluate(command.cardNumber());
        if (!decision.valid()) {
            return rejected(command, new PurchaseResult.InvalidRequest("cardNumber"), "invalid_card");
        }
        if (command.eventId() == null) {
            return rejected(command, new PurchaseResult.EventNotAvailable(), "event_not_available");
        }

        // 2. T-01: lock exclusivo → status → ocupadas → ingresso pending (preço sob lock) → job.
        PurchaseResult result = tx.execute(status -> {
            EventSnapshot event = locks.lockForUpdate(command.eventId()).orElse(null);
            if (event == null || event.status() != EventStatus.PUBLISHED) {
                return new PurchaseResult.EventNotAvailable();
            }
            int occupied = occupancy.countOccupied(event.id());
            if (occupied >= event.capacity()) {
                return new PurchaseResult.SoldOut();
            }
            TicketView ticket = lifecycle.createPending(new NewTicket(event.id(), command.channel(),
                    command.participantId(), command.partnerId(), command.buyerEmail(), event.priceCents()));
            payments.schedule(ticket.id(), decision);
            return new PurchaseResult.Accepted(ticket);
        });

        // 3. Depois do commit.
        if (result instanceof PurchaseResult.Accepted accepted) {
            log.info("purchase.accepted eventId={} ticketId={} channel={} priceCents={} delayMs={}",
                    command.eventId(), accepted.ticket().id(), command.channel().value(),
                    accepted.ticket().priceCents(), decision.delay().toMillis());
            return result;
        }
        return rejected(command, result, result instanceof PurchaseResult.SoldOut ? "sold_out" : "event_not_available");
    }

    private static PurchaseResult rejected(PurchaseCommand command, PurchaseResult result, String reason) {
        log.info("purchase.rejected eventId={} channel={} reason={}", command.eventId(), command.channel().value(),
                reason);
        return result;
    }

    private static void requireOwner(PurchaseCommand command) {
        boolean ok = switch (command.channel()) {
            case STOREFRONT -> command.participantId() != null && command.partnerId() == null;
            case PARTNER -> command.partnerId() != null && command.participantId() == null;
        };
        if (!ok) {
            // Erro de programação do adaptador, não dado do cliente: o ator vem da sessão ou da chave.
            throw new IllegalArgumentException("comprador incompatível com o canal " + command.channel().value());
        }
    }
}
