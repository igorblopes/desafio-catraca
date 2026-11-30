package br.com.catraca.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.dashboard.api.DashboardQuery;
import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Fórmulas da consulta única sobre o PostgreSQL real, com ingressos inseridos por fixture
 * (TASK-F07-002; TS-F07-001, TS-F07-002; CP-F07-01). As fixtures isolam cada status da matriz de
 * contribuição; os fluxos reais (compras, pagamento, check-in, cancelamento) estão em
 * {@code DashboardHttpIT}. Validações do implementador, não avaliação.
 */
@IntegrationTest
class DashboardMetricsIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private DashboardQuery dashboard;

    private Fixtures fx;
    private UUID organizer;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(jdbc);
        organizer = fx.user("organizer");
    }

    /** Ingresso com preço histórico, canal e check-in escolhidos (o dono do canal é criado na hora). */
    private void ticket(UUID event, String status, long priceCents, boolean checkedIn, String channel) {
        UUID id = UUID.randomUUID();
        boolean partner = "partner".equals(channel);
        jdbc.update("""
                insert into tickets (id, code, event_id, participant_id, partner_id, channel, price_cents, buyer_email,
                                     status, checked_in, checked_in_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, case when ? then now() end)""",
                id, "DB" + id.toString().replace("-", "").substring(0, 20), event,
                partner ? null : fx.user("participant"), partner ? fx.partner() : null, channel, priceCents,
                partner ? "comprador@example.com" : null, status, checkedIn, checkedIn);
    }

    private void ticket(UUID event, String status, long priceCents) {
        ticket(event, status, priceCents, false, "storefront");
    }

    private EventMetrics metrics(UUID event) {
        return dashboard.metrics(event, organizer).orElseThrow();
    }

    private UUID event(String status, int capacity) {
        return fx.event(organizer, status, capacity, 10_000);
    }

    /** Matriz de contribuição (F07 spec §4): um ingresso em cada estado, evento com lotação 10. */
    static Stream<Arguments> contributionMatrix() {
        return Stream.of(
                // status, checkedIn, confirmed, pending, checkIns, available, revenue, refunded
                Arguments.of("pending", false, 0, 1, 0, 9, 0L, 0),
                Arguments.of("confirmed", false, 1, 0, 0, 9, 12_345L, 0),
                Arguments.of("confirmed", true, 1, 0, 1, 9, 12_345L, 0),
                Arguments.of("declined", false, 0, 0, 0, 10, 0L, 0),
                Arguments.of("cancelled", false, 0, 0, 0, 10, 0L, 0),
                Arguments.of("refunded", false, 0, 0, 0, 10, 0L, 1),
                Arguments.of("refunded", true, 0, 0, 0, 10, 0L, 1));
    }

    @ParameterizedTest(name = "[TS-F07-001] {0} checkedIn={1}")
    @MethodSource("contributionMatrix")
    @DisplayName("[TS-F07-001][AC-F07-002..009] cada status contribui só para os indicadores da R12")
    void contributionOfEachStatus(String status, boolean checkedIn, int confirmed, int pending, int checkIns,
            int available, long revenue, int refunded) {
        UUID event = event("published", 10);
        ticket(event, status, 12_345, checkedIn, "storefront");
        assertThat(metrics(event))
                .isEqualTo(new EventMetrics(confirmed, pending, checkIns, available, revenue, refunded));
    }

    @Test
    @DisplayName("[TS-F07-001][TS-F07-002][CT-F07-002a][CT-F07-005][AC-F07-002..004][AC-F07-006][AC-F07-008..010][AC-F07-012] fixture do contrato: 3 / 2 / 1 / 5 / 35000 / 1")
    void contractFixtureA() {
        UUID event = event("published", 10);
        ticket(event, "pending", 10_000);
        ticket(event, "pending", 10_000);
        ticket(event, "confirmed", 10_000);
        ticket(event, "confirmed", 10_000, true, "partner");
        ticket(event, "confirmed", 15_000);
        for (int i = 0; i < 4; i++) {
            ticket(event, "declined", 10_000);
        }
        ticket(event, "cancelled", 10_000);
        ticket(event, "refunded", 10_000, true, "storefront");

        assertThat(metrics(event)).isEqualTo(new EventMetrics(3, 2, 1, 5, 35_000, 1));
    }

    @Test
    @DisplayName("[TS-F07-001][CT-F07-002b][AC-F07-008][AC-F07-009] sem confirmed: receita 0 e confirmados 0")
    void contractFixtureB() {
        UUID event = event("published", 10);
        ticket(event, "pending", 10_000);
        ticket(event, "declined", 10_000);
        ticket(event, "cancelled", 10_000);
        ticket(event, "refunded", 10_000, true, "partner");

        assertThat(metrics(event)).isEqualTo(new EventMetrics(0, 1, 0, 9, 0, 1));
    }

    @Test
    @DisplayName("[TS-F07-001] evento sem ingressos: zeros e vagas = lotação (uma linha, não vazio)")
    void emptyEvent() {
        assertThat(metrics(event("published", 5))).isEqualTo(new EventMetrics(0, 0, 0, 5, 0, 0));
        assertThat(metrics(event("draft", 7))).isEqualTo(new EventMetrics(0, 0, 0, 7, 0, 0));
    }

    @Test
    @DisplayName("[TS-F07-001][CT-F07-004][AC-F07-007] evento cancelado: vagas 0 (com e sem ingressos)")
    void cancelledEventHasNoSeats() {
        assertThat(metrics(event("cancelled", 5))).isEqualTo(new EventMetrics(0, 0, 0, 0, 0, 0));

        UUID withTickets = event("cancelled", 5);
        ticket(withTickets, "refunded", 10_000, true, "storefront");
        ticket(withTickets, "refunded", 15_000);
        ticket(withTickets, "cancelled", 10_000);
        ticket(withTickets, "declined", 10_000);
        assertThat(metrics(withTickets)).isEqualTo(new EventMetrics(0, 0, 0, 0, 0, 2));
    }

    @Test
    @DisplayName("[TS-F07-002][AC-F07-010][INV-008] receita usa tickets.price_cents, nunca o preço atual do evento")
    void revenueUsesHistoricalPrice() {
        UUID event = event("published", 10);
        ticket(event, "confirmed", 10_000);
        ticket(event, "confirmed", 10_000, false, "partner");
        ticket(event, "confirmed", 15_000, false, "partner");
        assertThat(metrics(event).revenueCents()).isEqualTo(35_000);

        jdbc.update("update events set price_cents = 99999 where id = ?", event);
        assertThat(metrics(event).revenueCents()).isEqualTo(35_000);
    }

    @Test
    @DisplayName("[TS-F07-002] centavos exatos: 1.250,50 + 1.250,50 + 1.250,51 e total acima do limite de int")
    void exactCents() {
        UUID event = event("published", 10);
        ticket(event, "confirmed", 125_050);
        ticket(event, "confirmed", 125_050);
        ticket(event, "confirmed", 125_051);
        assertThat(metrics(event).revenueCents()).isEqualTo(375_151);

        UUID big = event("published", 3);
        ticket(big, "confirmed", 2_000_000_000L);
        ticket(big, "confirmed", 2_000_000_000L);
        assertThat(metrics(big).revenueCents()).isEqualTo(4_000_000_000L);
    }

    @Test
    @DisplayName("[TS-F07-001][INV-011][R13] indicadores só do evento pedido e só do dono (outro organizador = vazio)")
    void scopedToEventAndOwner() {
        UUID mine = event("published", 10);
        UUID other = event("published", 10);
        ticket(mine, "confirmed", 10_000);
        ticket(other, "confirmed", 50_000);
        ticket(other, "pending", 10_000);
        assertThat(metrics(mine)).isEqualTo(new EventMetrics(1, 0, 0, 9, 10_000, 0));

        UUID stranger = fx.user("organizer");
        assertThat(dashboard.metrics(mine, stranger)).isEmpty();
        assertThat(dashboard.metrics(UUID.randomUUID(), organizer)).isEmpty();
    }

    @Test
    @DisplayName("[TS-F07-003][AC-F07-014] consultar o painel não altera nenhuma linha de events nem tickets")
    void readDoesNotWrite() {
        UUID event = event("published", 10);
        ticket(event, "confirmed", 10_000, true, "storefront");
        ticket(event, "pending", 10_000);
        var before = jdbc.queryForList("select * from tickets where event_id = ? order by id", event);
        var eventBefore = jdbc.queryForMap("select * from events where id = ?", event);
        for (int i = 0; i < 3; i++) {
            metrics(event);
        }
        assertThat(jdbc.queryForList("select * from tickets where event_id = ? order by id", event))
                .isEqualTo(before);
        assertThat(jdbc.queryForMap("select * from events where id = ?", event)).isEqualTo(eventBefore);
    }
}
