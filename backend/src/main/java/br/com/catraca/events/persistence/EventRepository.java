package br.com.catraca.events.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.events.api.EventStatus;
import br.com.catraca.events.api.EventSummary;
import br.com.catraca.events.api.EventView;
import br.com.catraca.events.domain.EventDetails;

/**
 * SQL de gestão e leitura de {@code events} (TASK-F02-003). Regras de posse e de status ficam no
 * próprio {@code WHERE} (INV-006, INV-011): mesmo que o serviço errasse, um UPDATE nunca altera
 * evento de outro organizador nem evento cancelado. Lock não é feito aqui: só em
 * {@link JdbcEventLocks} (ARCH-09). A passagem para {@code cancelled} é só de
 * {@link JdbcEventCancellation}.
 */
@Component
public class EventRepository {

    private static final String COLUMNS = "id, organizer_id, name, starts_at, venue, capacity, price_cents, status";

    private final JdbcClient jdbc;

    EventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Novo evento sempre em {@code draft}; o dono vem do ator autenticado (B-F02-01). */
    public void insertDraft(UUID id, UUID organizerId, EventDetails details) {
        jdbc.sql("""
                        insert into events (id, organizer_id, name, starts_at, venue, capacity, price_cents, status)
                        values (:id, :organizerId, :name, :startsAt, :venue, :capacity, :priceCents, :draft)""")
                .param("id", id)
                .param("organizerId", organizerId)
                .param("name", details.name())
                .param("startsAt", OffsetDateTime.ofInstant(details.startsAt(), ZoneOffset.UTC))
                .param("venue", details.venue())
                .param("capacity", details.capacity())
                .param("priceCents", details.priceCents())
                .param("draft", EventStatus.DRAFT.value())
                .update();
    }

    /**
     * Edição condicional (B-F02-02; T-08, T-09, T-14). Chamar com o lock do evento obtido na
     * mesma transação.
     *
     * @return {@code true} se uma linha do dono, não cancelada, foi alterada
     */
    public boolean updateDetails(UUID id, UUID organizerId, EventDetails details) {
        return jdbc.sql("""
                        update events
                           set name = :name, starts_at = :startsAt, venue = :venue, capacity = :capacity,
                               price_cents = :priceCents, updated_at = now()
                         where id = :id and organizer_id = :organizerId and status <> :cancelled""")
                .param("name", details.name())
                .param("startsAt", OffsetDateTime.ofInstant(details.startsAt(), ZoneOffset.UTC))
                .param("venue", details.venue())
                .param("capacity", details.capacity())
                .param("priceCents", details.priceCents())
                .param("id", id)
                .param("organizerId", organizerId)
                .param("cancelled", EventStatus.CANCELLED.value())
                .update() == 1;
    }

    /**
     * {@code draft -> published} condicional (B-F02-03). Chamar com o lock do evento.
     *
     * @return {@code true} se o evento do dono estava em {@code draft}
     */
    public boolean publishDraft(UUID id, UUID organizerId) {
        return jdbc.sql("""
                        update events
                           set status = :published, published_at = now(), updated_at = now()
                         where id = :id and organizer_id = :organizerId and status = :draft""")
                .param("published", EventStatus.PUBLISHED.value())
                .param("id", id)
                .param("organizerId", organizerId)
                .param("draft", EventStatus.DRAFT.value())
                .update() == 1;
    }

    public Optional<EventView> findOwned(UUID id, UUID organizerId) {
        return jdbc.sql("select " + COLUMNS + " from events where id = :id and organizer_id = :organizerId")
                .param("id", id)
                .param("organizerId", organizerId)
                .query(EventRepository::map)
                .optional();
    }

    public List<EventView> listOwned(UUID organizerId) {
        return jdbc.sql("select " + COLUMNS + " from events where organizer_id = :organizerId order by starts_at, id")
                .param("organizerId", organizerId)
                .query(EventRepository::map)
                .list();
    }

    /** Publicados (o status {@code published} já exclui rascunho e cancelado), por data. */
    public List<EventView> listPublished() {
        return jdbc.sql("select " + COLUMNS + " from events where status = :published order by starts_at, id")
                .param("published", EventStatus.PUBLISHED.value())
                .query(EventRepository::map)
                .list();
    }

    public Optional<EventView> findPublished(UUID id) {
        return jdbc.sql("select " + COLUMNS + " from events where id = :id and status = :published")
                .param("id", id)
                .param("published", EventStatus.PUBLISHED.value())
                .query(EventRepository::map)
                .optional();
    }

    public List<EventSummary> findSummaries(Collection<UUID> ids) {
        return jdbc.sql("select id, name, starts_at, status from events where id in (:ids)")
                .param("ids", List.copyOf(ids))
                .query((rs, n) -> new EventSummary(rs.getObject("id", UUID.class), rs.getString("name"),
                        rs.getObject("starts_at", OffsetDateTime.class).toInstant(),
                        EventStatus.fromValue(rs.getString("status"))))
                .list();
    }

    private static EventView map(ResultSet rs, int rowNum) throws SQLException {
        return new EventView(
                rs.getObject("id", UUID.class),
                rs.getObject("organizer_id", UUID.class),
                rs.getString("name"),
                rs.getObject("starts_at", OffsetDateTime.class).toInstant(),
                rs.getString("venue"),
                rs.getInt("capacity"),
                rs.getLong("price_cents"),
                EventStatus.fromValue(rs.getString("status")));
    }
}
