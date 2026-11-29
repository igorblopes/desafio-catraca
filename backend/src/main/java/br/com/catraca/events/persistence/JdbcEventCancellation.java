package br.com.catraca.events.persistence;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.events.api.EventCancellation;
import br.com.catraca.events.api.EventStatus;

@Component
class JdbcEventCancellation implements EventCancellation {

    private static final Logger log = LoggerFactory.getLogger(JdbcEventCancellation.class);

    private final JdbcClient jdbc;

    JdbcEventCancellation(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean markCancelled(UUID eventId) {
        Transactions.requireActive("EventCancellation");
        int rows = jdbc.sql("""
                        update events
                           set status = :cancelled, cancelled_at = now(), updated_at = now()
                         where id = :id and status = :published""")
                .param("cancelled", EventStatus.CANCELLED.value())
                .param("published", EventStatus.PUBLISHED.value())
                .param("id", eventId)
                .update();
        if (rows == 1) {
            log.info("event.cancelled eventId={}", eventId);
        }
        return rows == 1;
    }
}
