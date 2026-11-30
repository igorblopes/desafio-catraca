package br.com.catraca.cancellation.application;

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

import br.com.catraca.cancellation.api.CancellationResult;
import br.com.catraca.cancellation.api.CancellationResult.Cancelled;
import br.com.catraca.cancellation.api.CancellationResult.NotCancellable;
import br.com.catraca.cancellation.api.EventCancellationService;
import br.com.catraca.cancellation.domain.CancellationRules;
import br.com.catraca.events.api.EventCancellation;
import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.tickets.api.CancelCounts;
import br.com.catraca.tickets.api.TicketLifecycle;

/**
 * Cancelamento de evento em <strong>uma única transação</strong> (T-11; ADR-007; F06 spec §14
 * B-F06-01, §21, §22), em {@code READ COMMITTED}:
 * <ol>
 *   <li>{@link EventLocks#lockOwnedForUpdate}: lock exclusivo (P2) na linha do evento com o dono no
 *       {@code WHERE}, tomado <strong>antes</strong> de qualquer leitura. Vazio = inexistente ou de
 *       outro organizador: nada é lido nem alterado (404).</li>
 *   <li>Status lido sob o lock: diferente de {@code published} = {@link NotCancellable} (rascunho
 *       ou repetição do cancelamento), sem nenhuma escrita.</li>
 *   <li>{@link EventCancellation#markCancelled}: única passagem para {@code cancelled}
 *       ({@code UPDATE} condicional), grava {@code cancelled_at}.</li>
 *   <li>{@link TicketLifecycle#cancelAllForEvent}: numa só instrução, {@code pending -> cancelled}
 *       e {@code confirmed -> refunded}; {@code declined}, {@code cancelled} e {@code refunded} não
 *       são tocados; código, preço, comprador e {@code checked_in} ficam como estavam.</li>
 * </ol>
 *
 * <p><strong>Ponto lógico do cancelamento = commit de T-11.</strong> O lock X é incompatível com o
 * X da compra e da edição e com o S do worker de pagamento e do check-in, então toda operação
 * concorrente fica inteiramente antes ou inteiramente depois do commit:
 * <ul>
 *   <li>compra antes: o ingresso {@code pending} criado entra na contagem e vira {@code cancelled};
 *       compra depois: lê {@code cancelled} sob o próprio lock e é recusada sem criar ingresso;</li>
 *   <li>pagamento antes: o ingresso já é {@code confirmed} (vira {@code refunded}) ou
 *       {@code declined} (intacto); depois: o {@code UPDATE ... where status = 'pending'} do worker
 *       afeta 0 linhas e o job termina {@code ignored_not_pending} (INV-007);</li>
 *   <li>check-in antes: entrada liberada e o ingresso vira {@code refunded} com
 *       {@code checked_in = true} preservado (OPEN-P-12); depois: regra 2 da R10, "Evento
 *       cancelado";</li>
 *   <li>edição ou publicação antes: aplicada; depois: 409 {@code event_cancelled}.</li>
 * </ul>
 * Nenhum lock é mantido esperando o gateway, e os jobs de pagamento não são alterados.
 *
 * <p>Falha técnica (lock timeout de 5 s, deadlock, banco) faz rollback total: o evento continua
 * {@code published} e os ingressos intactos; a exceção é propagada.
 */
@Service
class TransactionalEventCancellationService implements EventCancellationService {

    private static final Logger log = LoggerFactory.getLogger(TransactionalEventCancellationService.class);

    private final EventLocks locks;
    private final EventCancellation events;
    private final TicketLifecycle tickets;
    private final TransactionTemplate tx;

    TransactionalEventCancellationService(EventLocks locks, EventCancellation events, TicketLifecycle tickets,
            PlatformTransactionManager transactions) {
        this.locks = locks;
        this.events = events;
        this.tickets = tickets;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Optional<CancellationResult> cancel(UUID eventId, Actor actor) {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(actor, "actor");
        if (actor.role() != Role.ORGANIZER) {
            log.info("authz.denied resource=event eventId={} actorId={} role={} operation=cancel", eventId,
                    actor.id(), actor.role());
            throw new AccessDeniedException("cancelamento exige organizador");
        }
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            // O resultado só pode ser devolvido depois do commit do próprio cancelamento.
            throw new IllegalStateException(
                    "EventCancellationService.cancel não pode ser chamado dentro de outra transação");
        }

        long started = System.nanoTime();
        log.info("event.cancel_requested eventId={} organizerId={}", eventId, actor.id());
        Optional<CancellationResult> result = Optional.ofNullable(tx.execute(status -> cancelLocked(eventId, actor)));
        long durationMs = (System.nanoTime() - started) / 1_000_000;

        // Depois do commit.
        if (result.isEmpty()) {
            log.info("authz.denied resource=event eventId={} actorId={} operation=cancel", eventId, actor.id());
        } else if (result.get() instanceof Cancelled c) {
            log.info("event.cancelled eventId={} organizerId={} cancelledPending={} refundedConfirmed={} durationMs={}",
                    eventId, actor.id(), c.pendingCancelled(), c.confirmedRefunded(), durationMs);
        } else if (result.get() instanceof NotCancellable n) {
            log.info("event.cancel_rejected eventId={} organizerId={} status={} durationMs={}", eventId, actor.id(),
                    n.current().value(), durationMs);
        }
        return result;
    }

    private CancellationResult cancelLocked(UUID eventId, Actor actor) {
        EventSnapshot event = locks.lockOwnedForUpdate(eventId, actor.id()).orElse(null);
        if (event == null) {
            return null;
        }
        if (!CancellationRules.isCancellable(event.status())) {
            return new NotCancellable(event.status());
        }
        if (!events.markCancelled(eventId)) {
            // Sob o lock X o status lido não muda: chegar aqui é estado inesperado (rollback).
            throw new IllegalStateException("evento publicado não passou para cancelled: " + eventId);
        }
        CancelCounts counts = tickets.cancelAllForEvent(eventId);
        return new Cancelled(counts.pendingCancelled(), counts.confirmedRefunded());
    }
}
