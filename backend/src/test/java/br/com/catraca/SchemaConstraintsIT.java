package br.com.catraca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

@IntegrationTest
class SchemaConstraintsIT {

    private static final String CHECK = "23514";
    private static final String UNIQUE = "23505";

    @Autowired
    private JdbcTemplate jdbc;

    private Fixtures fixtures;
    private UUID organizer;
    private UUID participant;
    private UUID event;

    @BeforeEach
    void setUp() {
        fixtures = new Fixtures(jdbc);
        organizer = fixtures.user("organizer");
        participant = fixtures.user("participant");
        event = fixtures.event(organizer, "published", 10, 10_000);
    }

    @Test
    @DisplayName("[TS-FND-001][CT-FND-001] o esquema tem exatamente as cinco tabelas de negócio")
    void fiveTables() {
        assertThat(jdbc.queryForList("select table_name from information_schema.tables where table_schema = 'public' "
                + "and table_name <> 'flyway_schema_history' order by 1", String.class))
                .containsExactly("events", "partner_credentials", "payment_jobs", "tickets", "users");
    }

    @ParameterizedTest(name = "[TS-FND-001][CT-FND-001] rejeita {0}")
    @CsvSource(delimiter = '|', value = {
            "status fora dos literais|approved|storefront|true|false|false",
            "canal desconhecido|pending|boxoffice|true|false|false",
            "partner sem partner_id|pending|partner|false|false|false",
            "vitrine sem participante|pending|storefront|false|false|false",
            "check-in sem data|confirmed|storefront|true|true|false",
            "data de check-in sem check-in|confirmed|storefront|true|false|true",
            "check-in em pendente|pending|storefront|true|true|true",
    })
    void rejectsInvalidTickets(String label, String status, String channel, boolean withParticipant,
            boolean checkedIn, boolean withCheckedInAt) {
        assertSqlState(CHECK, () -> jdbc.update("""
                insert into tickets (id, code, event_id, participant_id, channel, price_cents, status, checked_in,
                                     checked_in_at)
                values (?, ?, ?, ?, ?, 10000, ?, ?, case when ? then now() end)""",
                UUID.randomUUID(), shortCode(), event, withParticipant ? participant : null, channel, status,
                checkedIn, withCheckedInAt));
    }

    @Test
    @DisplayName("[TS-FND-001][CT-FND-001] venda de parceiro exige buyer_email; vitrine aceita nulo")
    void buyerEmail() {
        UUID partner = fixtures.partner();
        assertSqlState(CHECK, () -> jdbc.update("insert into tickets (id, code, event_id, partner_id, channel, "
                + "price_cents, status) values (?, ?, ?, ?, 'partner', 10000, 'pending')",
                UUID.randomUUID(), shortCode(), event, partner));
        assertThat(jdbc.update("insert into tickets (id, code, event_id, participant_id, channel, price_cents, status) "
                + "values (?, ?, ?, ?, 'storefront', 10000, 'pending')",
                UUID.randomUUID(), shortCode(), event, participant)).isEqualTo(1);
    }

    @Test
    @DisplayName("[TS-FND-001][CT-FND-001] código de ingresso é único")
    void duplicateCode() {
        String code = shortCode();
        String insert = "insert into tickets (id, code, event_id, participant_id, channel, price_cents, status) "
                + "values (?, ?, ?, ?, 'storefront', 10000, 'pending')";
        jdbc.update(insert, UUID.randomUUID(), code, event, participant);
        assertSqlState(UNIQUE, () -> jdbc.update(insert, UUID.randomUUID(), code, event, participant));
    }

    @ParameterizedTest(name = "[TS-FND-001][CT-FND-001] evento com lotação {0} e preço {1} é rejeitado")
    @CsvSource({ "0, 10000", "5, 0", "5, -1" })
    void rejectsInvalidEvents(int capacity, long price) {
        assertSqlState(CHECK, () -> fixtures.event(organizer, "draft", capacity, price));
    }

    @Test
    @DisplayName("[TS-FND-001] cancelled_at acompanha o status cancelado")
    void cancelledAtMatchesStatus() {
        assertSqlState(CHECK, () -> jdbc.update("update events set status = 'cancelled' where id = ?", event));
    }

    private static String shortCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    private static void assertSqlState(String expected, Runnable action) {
        assertThatThrownBy(action::run).isInstanceOf(DataAccessException.class)
                .rootCause().isInstanceOfSatisfying(SQLException.class,
                        e -> assertThat(e.getSQLState()).isEqualTo(expected));
    }
}
