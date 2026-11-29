package br.com.catraca.tickets.persistence;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.events.api.spi.OccupancyQuery;
import br.com.catraca.tickets.api.TicketStatus;

/** Vagas ocupadas derivadas dos ingressos: só {@code pending} e {@code confirmed} (R05). */
@Component
class TicketOccupancyQuery implements OccupancyQuery {

    private final JdbcClient jdbc;

    TicketOccupancyQuery(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public int countOccupied(UUID eventId) {
        return jdbc.sql("select count(*) from tickets where event_id = :eventId and status in (:pending, :confirmed)")
                .param("eventId", eventId)
                .param("pending", TicketStatus.PENDING.value())
                .param("confirmed", TicketStatus.CONFIRMED.value())
                .query(Integer.class)
                .single();
    }
}
