package br.com.catraca.events.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.events.api.EventStatus;

/** Única classe que trava linhas de {@code events} (concurrency.md P1–P9). */
@Component
class JdbcEventLocks implements EventLocks {

    private static final Logger log = LoggerFactory.getLogger(JdbcEventLocks.class);
    /** SQLSTATE do PostgreSQL para lock_timeout esgotado. */
    private static final String LOCK_NOT_AVAILABLE = "55P03";

    private static final String SELECT = """
            select id, organizer_id, status, capacity, price_cents, starts_at
              from events
             where id = :id""";
    private static final String OWNED = " and organizer_id = :organizerId";
    private static final String FOR_UPDATE = " for update";
    private static final String FOR_SHARE = " for share";

    private final JdbcClient jdbc;

    JdbcEventLocks(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<EventSnapshot> lockForUpdate(UUID eventId) {
        return lock(SELECT + FOR_UPDATE, eventId, null);
    }

    @Override
    public Optional<EventSnapshot> lockForShare(UUID eventId) {
        return lock(SELECT + FOR_SHARE, eventId, null);
    }

    @Override
    public Optional<EventSnapshot> lockOwnedForUpdate(UUID eventId, UUID organizerId) {
        return lock(SELECT + OWNED + FOR_UPDATE, eventId, requireOwner(organizerId));
    }

    @Override
    public Optional<EventSnapshot> lockOwnedForShare(UUID eventId, UUID organizerId) {
        return lock(SELECT + OWNED + FOR_SHARE, eventId, requireOwner(organizerId));
    }

    private static UUID requireOwner(UUID organizerId) {
        if (organizerId == null) {
            throw new IllegalArgumentException("organizerId é obrigatório");
        }
        return organizerId;
    }

    private Optional<EventSnapshot> lock(String sql, UUID eventId, UUID organizerId) {
        Transactions.requireActive("EventLocks");
        // P9: vale só até o fim desta transação.
        jdbc.sql("set local lock_timeout = '5s'").update();
        var statement = jdbc.sql(sql).param("id", eventId);
        if (organizerId != null) {
            statement = statement.param("organizerId", organizerId);
        }
        try {
            return statement.query(JdbcEventLocks::map).optional();
        } catch (DataAccessException e) {
            if (e.getMostSpecificCause() instanceof SQLException cause && LOCK_NOT_AVAILABLE.equals(cause.getSQLState())) {
                // Erro técnico: nunca vira resultado de negócio (concurrency.md P9).
                log.warn("tx.lock_timeout eventId={}", eventId);
                throw new CannotAcquireLockException("tempo esgotado ao travar o evento (lock timeout)", e);
            }
            throw e;
        }
    }

    private static EventSnapshot map(ResultSet rs, int rowNum) throws SQLException {
        return new EventSnapshot(
                rs.getObject("id", UUID.class),
                rs.getObject("organizer_id", UUID.class),
                EventStatus.fromValue(rs.getString("status")),
                rs.getInt("capacity"),
                rs.getLong("price_cents"),
                rs.getObject("starts_at", OffsetDateTime.class).toInstant());
    }
}
