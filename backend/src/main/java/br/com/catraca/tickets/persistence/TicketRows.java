package br.com.catraca.tickets.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.UUID;

import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;

/** Leitura das colunas que formam um {@link TicketView}. */
final class TicketRows {

    static final String COLUMNS =
            "id, code, event_id, status, checked_in, price_cents, channel, participant_id, created_at";

    private TicketRows() {
    }

    static TicketView map(ResultSet rs, int rowNum) throws SQLException {
        return new TicketView(
                rs.getObject("id", UUID.class),
                rs.getString("code"),
                rs.getObject("event_id", UUID.class),
                TicketStatus.fromValue(rs.getString("status")),
                rs.getBoolean("checked_in"),
                rs.getLong("price_cents"),
                Channel.fromValue(rs.getString("channel")),
                rs.getObject("participant_id", UUID.class),
                rs.getObject("created_at", OffsetDateTime.class).toInstant());
    }
}
