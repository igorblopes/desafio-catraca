package br.com.catraca.checkin.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.checkin.api.CheckInOutcome;
import br.com.catraca.checkin.api.CheckInResult;
import br.com.catraca.checkin.api.CheckInService;
import br.com.catraca.checkin.domain.CheckInRules;
import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketView;

/**
 * Check-in transacional (CAP-F05-001; T-10; architecture.md §17; concurrency.md §8).
 *
 * <p><strong>Transação T-10</strong>, própria, em {@code READ COMMITTED}:
 * <ol>
 *   <li>{@link EventLocks#lockOwnedForShare}: lock compartilhado (P3) na linha do evento, com o
 *       dono no {@code WHERE}. Vazio = evento inexistente ou de outro organizador: a operação
 *       termina antes da precedência, sem ler o ingresso (404, sem revelar se o código existe).</li>
 *   <li>{@link TicketQueries#findByCode} com o código normalizado.</li>
 *   <li>{@link CheckInRules#decide}: precedência R10 sobre o ingresso lido e o status do evento
 *       lido sob o lock.</li>
 *   <li>Só se elegível: {@link TicketLifecycle#markCheckedIn}, o {@code UPDATE} condicional
 *       ({@code status = 'confirmed' and not checked_in}) que é a única escrita do check-in e não
 *       toca {@code status}, código, preço, evento nem comprador.</li>
 *   <li>Se o {@code UPDATE} afetou 0 linhas, outra transação mudou o ingresso depois da leitura:
 *       o ingresso é relido e a precedência reaplicada (nunca se assume "já utilizado").</li>
 * </ol>
 *
 * <p><strong>Por que só um check-in libera a entrada.</strong> Dois check-ins do mesmo código têm
 * locks S compatíveis no evento, mas o {@code UPDATE} trava a linha do ingresso: o segundo espera o
 * commit do primeiro e, em {@code READ COMMITTED}, reavalia o {@code WHERE} na versão nova
 * ({@code checked_in = true}) e afeta 0 linhas. Vale para conexões e transações independentes,
 * porque a garantia está no banco, não em memória.
 *
 * <p><strong>Cancelamento (F06).</strong> {@code EventCancellation} usa o lock exclusivo do
 * evento, incompatível com o S: um cancelamento em curso faz o check-in esperar o commit e então
 * ler {@code cancelled} (regra 2); um check-in em curso faz o cancelamento esperar. O resultado é
 * sempre o de uma ordem serial das duas operações. <strong>Pagamento.</strong> O worker usa o
 * mesmo lock S e o {@code UPDATE} condicional {@code pending -> confirmed}; se a confirmação ainda
 * não estava commitada quando o ingresso foi lido, a resposta é "Ingresso não confirmado" (check-in
 * serializado antes da confirmação), sem esperar o gateway.
 *
 * <p>"Entrada liberada" só é devolvida depois do commit: em rollback ou erro técnico (lock timeout
 * de 5 s, banco), a exceção é propagada e nada foi registrado.
 */
@Service
class TransactionalCheckInService implements CheckInService {

    private static final Logger log = LoggerFactory.getLogger(TransactionalCheckInService.class);

    private final EventLocks locks;
    private final TicketQueries tickets;
    private final TicketLifecycle lifecycle;
    private final TransactionTemplate tx;

    TransactionalCheckInService(EventLocks locks, TicketQueries tickets, TicketLifecycle lifecycle,
            PlatformTransactionManager transactions) {
        this.locks = locks;
        this.tickets = tickets;
        this.lifecycle = lifecycle;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Optional<CheckInResult> checkIn(UUID eventId, String code, Actor actor) {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(actor, "actor");
        if (actor.role() != Role.ORGANIZER) {
            log.info("authz.denied resource=checkin eventId={} actorId={} role={}", eventId, actor.id(), actor.role());
            throw new AccessDeniedException("check-in exige organizador");
        }
        String normalized = CheckInRules.normalizeCode(code)
                .orElseThrow(() -> new IllegalArgumentException("código vazio ou com mais de "
                        + CheckInRules.MAX_CODE_LENGTH + " caracteres"));
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            // O sucesso só pode ser devolvido depois do commit do próprio check-in.
            throw new IllegalStateException("CheckInService.checkIn não pode ser chamado dentro de outra transação");
        }

        Optional<CheckInResult> result = Optional.ofNullable(tx.execute(status -> decideAndRecord(eventId, normalized, actor)));

        // Depois do commit.
        if (result.isEmpty()) {
            log.info("authz.denied resource=event eventId={} actorId={} operation=checkin", eventId, actor.id());
        } else {
            log.info("checkin.result eventId={} ticketId={} organizerId={} outcome={}", eventId,
                    result.get().ticketId(), actor.id(), result.get().outcome());
        }
        return result;
    }

    private CheckInResult decideAndRecord(UUID eventId, String code, Actor actor) {
        EventSnapshot event = locks.lockOwnedForShare(eventId, actor.id()).orElse(null);
        if (event == null) {
            return null;
        }
        Optional<TicketView> ticket = tickets.findByCode(code);
        CheckInOutcome outcome = CheckInRules.decide(ticket, eventId, event.status());
        if (outcome != CheckInOutcome.ENTRY_ALLOWED) {
            return CheckInResult.of(outcome, ticket.map(TicketView::id).orElse(null));
        }
        UUID ticketId = ticket.orElseThrow().id();
        if (lifecycle.markCheckedIn(ticketId)) {
            return CheckInResult.of(CheckInOutcome.ENTRY_ALLOWED, ticketId);
        }
        // Corrida: outra transação alterou o ingresso entre a leitura e o UPDATE. A releitura é
        // um comando novo (snapshot novo em READ COMMITTED) e vê o que foi commitado.
        Optional<TicketView> reread = tickets.findById(ticketId);
        CheckInOutcome after = CheckInRules.decide(reread, eventId, event.status());
        log.info("checkin.conflict eventId={} ticketId={} outcome={}", eventId, ticketId, after);
        if (after == CheckInOutcome.ENTRY_ALLOWED) {
            // O UPDATE não aplicou, mas a releitura diz que aplicaria: estado inesperado, nunca
            // tratado como rejeição de negócio nem como entrada liberada.
            throw new IllegalStateException("check-in não aplicado para ingresso elegível: " + ticketId);
        }
        return CheckInResult.of(after, ticketId);
    }
}
