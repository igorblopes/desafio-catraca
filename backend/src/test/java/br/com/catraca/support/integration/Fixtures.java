package br.com.catraca.support.integration;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Dados mínimos inseridos por SQL para testes de integração. Cada chamada usa identificadores
 * novos, então os testes não dependem de limpeza nem de ordem (testing-guide §17).
 */
public final class Fixtures {

    private final JdbcTemplate jdbc;

    public Fixtures(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public UUID user(String role) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, 'x', 'Fixture', ?)",
                id, id + "@fixture.test", role);
        return id;
    }

    public UUID partner() {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into partner_credentials (id, name, key_hash) values (?, ?, ?)",
                id, "fixture-" + id, id.toString());
        return id;
    }

    public UUID event(UUID organizerId, String status, int capacity, long priceCents) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into events (id, organizer_id, name, venue, starts_at, capacity, price_cents, status,
                                    cancelled_at)
                values (?, ?, 'Evento', 'Local', now() + interval '30 days', ?, ?, ?,
                        case when ? = 'cancelled' then now() end)""",
                id, organizerId, capacity, priceCents, status, status);
        return id;
    }

    public UUID publishedEvent() {
        return event(user("organizer"), "published", 100, 10_000);
    }

    /** Ingresso de vitrine no status pedido, para um participante novo. */
    public UUID ticket(UUID eventId, String status) {
        return ticket(eventId, status, user("participant"), false);
    }

    public UUID ticket(UUID eventId, String status, UUID participantId, boolean checkedIn) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into tickets (id, code, event_id, participant_id, channel, price_cents, status, checked_in,
                                     checked_in_at)
                values (?, ?, ?, ?, 'storefront', 10000, ?, ?, case when ? then now() end)""",
                id, "FX" + id.toString().replace("-", "").substring(0, 20), eventId, participantId, status,
                checkedIn, checkedIn);
        return id;
    }
}
