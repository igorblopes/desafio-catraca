package br.com.catraca.tickets.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.tickets.api.CancelCounts;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;

/**
 * Todo SQL que escreve na tabela {@code tickets}. Usado exclusivamente por
 * {@code tickets.application.TicketLifecycleService} (ArchUnit, ARCH-06). Não existe operação que
 * altere {@code price_cents} (INV-008).
 */
@Component
public class TicketWriteRepository {

    private final JdbcClient jdbc;

    TicketWriteRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** @return vazio quando o código já existe. */
    public Optional<TicketView> insertPending(UUID id, String code, NewTicket ticket) {
        return jdbc.sql("""
                        insert into tickets (id, code, event_id, participant_id, partner_id, channel,
                                             price_cents, buyer_email, status)
                        values (:id, :code, :eventId, :participantId, :partnerId, :channel,
                                :priceCents, :buyerEmail, :status)
                        on conflict (code) do nothing
                        returning\s""" + TicketRows.COLUMNS)
                .param("id", id)
                .param("code", code)
                .param("eventId", ticket.eventId())
                .param("participantId", ticket.participantId())
                .param("partnerId", ticket.partnerId())
                .param("channel", ticket.channel().value())
                .param("priceCents", ticket.priceCents())
                .param("buyerEmail", ticket.buyerEmail())
                .param("status", TicketStatus.PENDING.value())
                .query(TicketRows::map)
                .optional();
    }

    public boolean changeStatus(UUID ticketId, TicketStatus from, TicketStatus to) {
        return jdbc.sql("""
                        update tickets set status = :to, status_changed_at = now()
                         where id = :id and status = :from""")
                .param("to", to.value())
                .param("from", from.value())
                .param("id", ticketId)
                .update() == 1;
    }

    public CancelCounts cancelAllForEvent(UUID eventId, TicketStatus pendingTo, TicketStatus confirmedTo) {
        return jdbc.sql("""
                        with changed as (
                            update tickets
                               set status = case status when :pending then :pendingTo else :confirmedTo end,
                                   status_changed_at = now()
                             where event_id = :eventId and status in (:pending, :confirmed)
                            returning status)
                        select count(*) filter (where status = :pendingTo)   as pending_cancelled,
                               count(*) filter (where status = :confirmedTo) as confirmed_refunded
                          from changed""")
                .param("pending", TicketStatus.PENDING.value())
                .param("confirmed", TicketStatus.CONFIRMED.value())
                .param("pendingTo", pendingTo.value())
                .param("confirmedTo", confirmedTo.value())
                .param("eventId", eventId)
                .query((rs, rowNum) -> new CancelCounts(rs.getInt("pending_cancelled"),
                        rs.getInt("confirmed_refunded")))
                .single();
    }

    public boolean markCheckedIn(UUID ticketId, TicketStatus requiredStatus) {
        return jdbc.sql("""
                        update tickets set checked_in = true, checked_in_at = now()
                         where id = :id and status = :status and not checked_in""")
                .param("id", ticketId)
                .param("status", requiredStatus.value())
                .update() == 1;
    }
}
