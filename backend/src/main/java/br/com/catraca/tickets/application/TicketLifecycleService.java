package br.com.catraca.tickets.application;

import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.catraca.tickets.api.CancelCounts;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;
import br.com.catraca.tickets.domain.TicketCodeGenerator;
import br.com.catraca.tickets.domain.TicketTransitions;
import br.com.catraca.tickets.domain.TicketTrigger;
import br.com.catraca.tickets.persistence.TicketWriteRepository;

/** Implementação única de {@link TicketLifecycle}: só ela usa o repositório de escrita. */
public class TicketLifecycleService implements TicketLifecycle {

    static final int CODE_ATTEMPTS = 5;

    private static final Logger log = LoggerFactory.getLogger(TicketLifecycleService.class);

    private final TicketWriteRepository tickets;
    private final TicketCodeGenerator codes;

    public TicketLifecycleService(TicketWriteRepository tickets, TicketCodeGenerator codes) {
        this.tickets = tickets;
        this.codes = codes;
    }

    @Override
    public TicketView createPending(NewTicket ticket) {
        requireTransaction();
        Objects.requireNonNull(ticket, "ticket");
        for (int attempt = 1; attempt <= CODE_ATTEMPTS; attempt++) {
            // Colisão de código não aborta a transação nem solta o lock: só o INSERT é repetido.
            var created = tickets.insertPending(UUID.randomUUID(), codes.next(), ticket);
            if (created.isPresent()) {
                log.info("ticket.transition ticketId={} from=none to={}", created.get().id(),
                        TicketStatus.PENDING.value());
                return created.get();
            }
        }
        throw new IllegalStateException("não foi possível gerar um código único em " + CODE_ATTEMPTS + " tentativas");
    }

    @Override
    public boolean confirm(UUID ticketId) {
        return apply(ticketId, TicketTrigger.APPROVAL);
    }

    @Override
    public boolean decline(UUID ticketId) {
        return apply(ticketId, TicketTrigger.DECLINE);
    }

    @Override
    public CancelCounts cancelAllForEvent(UUID eventId) {
        requireTransaction();
        CancelCounts counts = tickets.cancelAllForEvent(eventId,
                destination(TicketStatus.PENDING, TicketTrigger.EVENT_CANCELLATION),
                destination(TicketStatus.CONFIRMED, TicketTrigger.EVENT_CANCELLATION));
        log.info("ticket.transition eventId={} pendingCancelled={} confirmedRefunded={}", eventId,
                counts.pendingCancelled(), counts.confirmedRefunded());
        return counts;
    }

    @Override
    public boolean markCheckedIn(UUID ticketId) {
        requireTransaction();
        boolean marked = tickets.markCheckedIn(ticketId, TicketStatus.CONFIRMED);
        log.info("ticket.checkin ticketId={} applied={}", ticketId, marked);
        return marked;
    }

    private boolean apply(UUID ticketId, TicketTrigger trigger) {
        requireTransaction();
        TicketStatus from = TicketTransitions.singleOrigin(trigger);
        TicketStatus to = destination(from, trigger);
        boolean applied = tickets.changeStatus(ticketId, from, to);
        if (applied) {
            log.info("ticket.transition ticketId={} from={} to={}", ticketId, from.value(), to.value());
        } else {
            log.info("ticket.transition.ignored ticketId={} trigger={}", ticketId, trigger);
        }
        return applied;
    }

    private static TicketStatus destination(TicketStatus from, TicketTrigger trigger) {
        return TicketTransitions.destination(from, trigger).orElseThrow();
    }

    private static void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("TicketLifecycle exige uma transação ativa do chamador");
        }
    }
}
