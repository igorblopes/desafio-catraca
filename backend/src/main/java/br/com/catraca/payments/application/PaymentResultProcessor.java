package br.com.catraca.payments.application;

import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.payments.persistence.PaymentJobRepository;
import br.com.catraca.payments.persistence.PaymentJobRepository.PaymentJob;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketView;
import br.com.catraca.tickets.api.spi.PaymentOutcome;

/**
 * Aplica o resultado de <strong>um</strong> job vencido dentro da transação do chamador (T-05/T-06;
 * async-processing.md §3.2). Ordem de locks: job ({@code FOR UPDATE SKIP LOCKED}) → evento
 * ({@code FOR SHARE}, espera compra, edição e cancelamento em curso) → {@code UPDATE} condicional do
 * ingresso. A transição só acontece se o ingresso ainda estiver {@code pending}: confirmação não
 * ocupa vaga de novo, recusa libera a vaga uma única vez (a ocupação é derivada do status) e
 * ingresso {@code confirmed}, {@code declined}, {@code cancelled} ou {@code refunded} fica intacto.
 */
@Component
public class PaymentResultProcessor {

    /** Nota gravada em {@code payment_jobs.result_note} quando o ingresso já não estava pendente. */
    public static final String IGNORED_NOT_PENDING = "ignored_not_pending";

    private static final Logger log = LoggerFactory.getLogger(PaymentResultProcessor.class);

    private final PaymentJobRepository jobs;
    private final TicketQueries tickets;
    private final TicketLifecycle lifecycle;
    private final EventLocks locks;

    PaymentResultProcessor(PaymentJobRepository jobs, TicketQueries tickets, TicketLifecycle lifecycle,
            EventLocks locks) {
        this.jobs = jobs;
        this.tickets = tickets;
        this.lifecycle = lifecycle;
        this.locks = locks;
    }

    /** Resultado do processamento de um job. */
    public record Processed(UUID ticketId, String note) {
    }

    /** Trava o próximo job vencido; vazio se não houver nenhum. */
    public Optional<PaymentJob> claim() {
        requireTransaction();
        return jobs.claimNextDue();
    }

    /** Aplica o job já travado por {@link #claim()} na mesma transação. */
    public Processed apply(PaymentJob job) {
        requireTransaction();
        TicketView ticket = tickets.findById(job.ticketId())
                .orElseThrow(() -> new IllegalStateException("job sem ingresso: " + job.ticketId()));
        locks.lockForShare(ticket.eventId());
        boolean changed = job.outcome() == PaymentOutcome.APPROVED
                ? lifecycle.confirm(ticket.id())
                : lifecycle.decline(ticket.id());
        String note = changed ? "applied_" + job.outcome().value() : IGNORED_NOT_PENDING;
        jobs.markDone(job.ticketId(), note);
        if (changed) {
            log.info("payment.result_applied ticketId={} eventId={} outcome={} attempts={}", ticket.id(),
                    ticket.eventId(), job.outcome().value(), job.attempts());
        } else {
            TicketView current = tickets.findById(ticket.id()).orElse(ticket);
            log.info("payment.late_response_ignored ticketId={} eventId={} outcome={} status={}", ticket.id(),
                    ticket.eventId(), job.outcome().value(), current.status().value());
        }
        return new Processed(job.ticketId(), note);
    }

    private static void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("PaymentResultProcessor exige uma transação ativa");
        }
    }
}
