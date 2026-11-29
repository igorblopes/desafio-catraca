package br.com.catraca.tickets;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Compra pela vitrine com a aplicação real (HTTP, sessão, CSRF) e PostgreSQL real: R02, R03, R05,
 * R06, R07, R09 e R13 do lado do participante (CT-F03-001, 004, 005, 012..016, 019, 021).
 * Perfil {@code test}: os tempos do gateway são reduzidos e não são evidência dos oficiais.
 */
@IntegrationTest
class PurchaseIT {

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;

    private PurchaseFixtures f;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
    }

    @Test
    @DisplayName("[TS-F03-001][CT-F03-001] compra válida: 202 pending, ingresso do participante, vaga ocupada na hora")
    void validPurchaseIsPendingAndOccupiesSeat() {
        Account buyer = f.participant();
        UUID event = f.publishedEvent(5);

        Response r = f.purchase(buyer, event, "0003");

        assertThat(r.status()).as(r.body()).isEqualTo(202);
        assertThat(r.field("status")).isEqualTo("pending");
        assertThat(r.field("eventId")).isEqualTo(event.toString());
        assertThat(r.field("priceCents")).isEqualTo("10000");
        assertThat(r.field("code")).matches("[0-9A-Z]{8}");
        UUID ticket = UUID.fromString(r.field("ticketId"));
        assertThat(r.field("code")).isNotEqualTo(ticket.toString());
        Map<String, Object> row = jdbc.queryForMap(
                "select status, participant_id, partner_id, channel, buyer_email, checked_in from tickets where id = ?",
                ticket);
        assertThat(row).containsEntry("status", "pending").containsEntry("participant_id", buyer.id())
                .containsEntry("channel", "storefront").containsEntry("checked_in", false);
        assertThat(row.get("partner_id")).isNull();
        assertThat(publicSeats(event)).isEqualTo(4);
        assertThat(f.jobs(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[TS-F03-002][CT-F03-002] a compra responde sem esperar o gateway e sem transação aberta")
    void purchaseDoesNotWaitForGateway() {
        Account buyer = f.participant();
        UUID event = f.publishedEvent(5);
        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            Response r = f.purchase(buyer, event, "0003");
            Duration took = Duration.ofNanos(System.nanoTime() - start);
            assertThat(r.status()).isEqualTo(202);
            assertThat(r.field("status")).isEqualTo("pending");
            assertThat(took).isLessThan(Duration.ofSeconds(1));
        }
        Integer idle = jdbc.queryForObject("""
                select count(*) from pg_stat_activity
                 where datname = current_database() and state like 'idle in transaction%'
                   and now() - state_change > interval '1 second'""", Integer.class);
        assertThat(idle).isZero();
    }

    @Test
    @DisplayName("[CT-F03-004] um ingresso por operação: campo quantity é ignorado e não existe na tela")
    void oneTicketPerOperation() {
        Account buyer = f.participant();
        UUID event = f.publishedEvent(10);
        Response r = buyer.session().post("/api/me/events/" + event + "/purchases",
                "{\"cardNumber\":\"" + card("0002") + "\",\"quantity\":3}");
        assertThat(r.status()).isEqualTo(202);
        assertThat(f.tickets(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[TS-F03-003][CT-F03-005] cartão inválido: 422 antes de criar ingresso, job ou ocupar vaga")
    void invalidCardsCreateNothing() {
        Account buyer = f.participant();
        UUID event = f.publishedEvent(3);
        List<String> bodies = List.of(
                "{\"cardNumber\":\"" + card("0001").substring(1) + "\"}",            // 15 dígitos
                "{\"cardNumber\":\"" + card("0001") + "1\"}",                          // 17 dígitos
                "{\"cardNumber\":\"4000-0000-0000-0001\"}",
                "{\"cardNumber\":\"4000 0000 0000 0001\"}",
                "{\"cardNumber\":\"" + card("000A") + "\"}",
                "{\"cardNumber\":\"\"}",
                "{}",
                "{\"cardNumber\":null}",
                "{\"cardNumber\":" + card("0001") + "}",                                 // número JSON, não string
                "[]",
                "nao-e-json");
        for (String body : bodies) {
            Response r = buyer.session().post("/api/me/events/" + event + "/purchases", body);
            assertThat(r.status()).as("corpo inválido #%d", bodies.indexOf(body)).isEqualTo(422);
            assertThat(r.field("error")).isEqualTo("invalid_request");
        }
        assertThat(f.tickets(event)).isZero();
        assertThat(f.jobs(event)).isZero();
        assertThat(publicSeats(event)).isEqualTo(3);
    }

    @Test
    @DisplayName("[TS-F03-006][CT-F03-012] sem vagas: 409 sold_out com a mensagem Ingressos esgotados; vitrine com 0 vagas")
    void soldOut() {
        UUID event = f.publishedEvent(2);
        assertThat(f.purchase(f.participant(), event, "0001").status()).isEqualTo(202);
        assertThat(f.purchase(f.participant(), event, "0001").status()).isEqualTo(202);

        Response third = f.purchase(f.participant(), event, "0001");

        assertThat(third.status()).isEqualTo(409);
        assertThat(third.field("error")).isEqualTo("sold_out");
        assertThat(third.field("message")).isEqualTo("Ingressos esgotados");
        assertThat(f.tickets(event)).isEqualTo(2);
        assertThat(publicSeats(event)).isZero();
    }

    @Test
    @DisplayName("[TS-F03-006][CT-F03-013] evento em rascunho, cancelado, inexistente ou id malformado: 404 event_not_available")
    void unavailableEvents() {
        Account buyer = f.participant();
        UUID organizer = f.fixtures().user("organizer");
        UUID draft = f.fixtures().event(organizer, "draft", 5, 10_000);
        UUID cancelled = f.fixtures().event(organizer, "cancelled", 5, 10_000);
        for (String id : List.of(draft.toString(), cancelled.toString(), UUID.randomUUID().toString(), "abc")) {
            Response r = buyer.session().post("/api/me/events/" + id + "/purchases",
                    "{\"cardNumber\":\"" + card("0001") + "\"}");
            assertThat(r.status()).as(id).isEqualTo(404);
            assertThat(r.field("error")).isEqualTo("event_not_available");
        }
        assertThat(f.tickets(draft) + f.tickets(cancelled)).isZero();
        // Precedência: cartão inválido (422) vem antes de evento indisponível (404).
        Response both = buyer.session().post("/api/me/events/" + draft + "/purchases", "{\"cardNumber\":\"1\"}");
        assertThat(both.status()).isEqualTo(422);
    }

    @Test
    @DisplayName("[TS-F03-007][CT-F03-014] preço histórico: 10000, 10000 e, depois da alteração, 15000")
    void historicalPrice() {
        Account org = f.organizer();
        UUID event = f.publishedEvent(org.id(), 10, 10_000);
        Account buyer = f.participant();
        assertThat(f.purchase(buyer, event, "0001").status()).isEqualTo(202);
        assertThat(f.purchase(buyer, event, "0001").status()).isEqualTo(202);

        Response edit = org.session().put("/api/organizer/events/" + event, eventBody(10, 15_000));
        assertThat(edit.status()).as(edit.body()).isEqualTo(200);
        Response third = f.purchase(buyer, event, "0001");
        assertThat(third.field("priceCents")).isEqualTo("15000");

        assertThat(jdbc.queryForList("select price_cents from tickets where event_id = ? order by created_at, code",
                Long.class, event)).containsExactly(10_000L, 10_000L, 15_000L);
        List<Object> listed = jsonList(buyer.session().get("/api/me/tickets").body()).stream()
                .map(m -> m.get("priceCents")).toList();
        assertThat(listed).extracting(Object::toString).containsExactlyInAnyOrder("10000", "10000", "15000");
    }

    @Test
    @DisplayName("[TS-F03-010][CT-F03-015][CT-F03-016] Meus ingressos: só os do participante; alheio = 404; organizador = 403")
    void ticketsAreIsolatedPerParticipant() {
        Account p1 = f.participant();
        Account p2 = f.participant();
        UUID event = f.publishedEvent(10);
        String t1 = f.purchase(p1, event, "0003").field("ticketId");
        String t2 = f.purchase(p2, event, "0003").field("ticketId");

        List<Map<String, Object>> mine = jsonList(p1.session().get("/api/me/tickets").body());
        assertThat(mine).extracting(m -> m.get("ticketId")).containsExactly(t1);
        assertThat(mine.getFirst()).containsEntry("eventName", "Evento").containsEntry("status", "pending")
                .containsEntry("checkedIn", false).containsKeys("code", "eventId", "priceCents", "createdAt");

        assertThat(p1.session().get("/api/me/tickets/" + t1).status()).isEqualTo(200);
        Response foreign = p1.session().get("/api/me/tickets/" + t2);
        assertThat(foreign.status()).isEqualTo(404);
        assertThat(foreign.field("error")).isEqualTo("ticket_not_found");
        assertThat(foreign.body()).doesNotContain(t2.substring(0, 8)).doesNotContain(p2.id().toString());
        assertThat(p1.session().get("/api/me/tickets/" + UUID.randomUUID()).status()).isEqualTo(404);
        assertThat(p1.session().get("/api/me/tickets/abc").status()).isEqualTo(404);
        // Parâmetros de requisição não substituem a identidade da sessão.
        assertThat(jsonList(p1.session().get("/api/me/tickets?participantId=" + p2.id()).body()))
                .extracting(m -> m.get("ticketId")).containsExactly(t1);

        Account organizer = f.organizer();
        assertThat(organizer.session().get("/api/me/tickets").status()).isEqualTo(403);
        assertThat(organizer.session().get("/api/me/tickets/" + t1).status()).isEqualTo(403);
        assertThat(f.purchase(organizer, event, "0001").status()).isEqualTo(403);
    }

    @Test
    @DisplayName("[CT-F03-019] visitante recebe 401; ids, preço, status e código do corpo são ignorados")
    void actorComesFromSession() {
        UUID event = f.publishedEvent(10);
        BrowserSession anonymous = new BrowserSession(port);
        assertThat(anonymous.post("/api/me/events/" + event + "/purchases",
                "{\"cardNumber\":\"" + card("0001") + "\"}").status()).isEqualTo(401);
        assertThat(f.tickets(event)).isZero();

        Account p1 = f.participant();
        Account p2 = f.participant();
        Response r = p1.session().post("/api/me/events/" + event + "/purchases", "{\"cardNumber\":\"" + card("0003")
                + "\",\"participantId\":\"" + p2.id() + "\",\"priceCents\":1,\"status\":\"confirmed\","
                + "\"code\":\"HACKED01\",\"checkedIn\":true,\"channel\":\"partner\"}");
        assertThat(r.status()).isEqualTo(202);
        Map<String, Object> row = jdbc.queryForMap(
                "select participant_id, price_cents, status, code, checked_in, channel from tickets where id = ?",
                UUID.fromString(r.field("ticketId")));
        assertThat(row).containsEntry("participant_id", p1.id()).containsEntry("price_cents", 10_000L)
                .containsEntry("status", "pending").containsEntry("checked_in", false)
                .containsEntry("channel", "storefront");
        assertThat(row.get("code")).isNotEqualTo("HACKED01");
    }

    @Test
    @DisplayName("[CT-F03-021][XAC-F02-F03-004] lotação 5 com 2 pending e 2 confirmed: 3 recusada, 4 e 6 aceitas")
    void capacityChangeUsesRealOccupancy() {
        Account org = f.organizer();
        UUID event = f.publishedEvent(org.id(), 5, 10_000);
        Account buyer = f.participant();
        String c1 = f.purchase(buyer, event, "0001").field("ticketId");
        String c2 = f.purchase(buyer, event, "0001").field("ticketId");
        f.purchase(buyer, event, "0003");
        f.purchase(buyer, event, "0003");
        f.awaitStatus(UUID.fromString(c1), "confirmed", Duration.ofSeconds(10));
        f.awaitStatus(UUID.fromString(c2), "confirmed", Duration.ofSeconds(10));
        assertThat(f.occupied(event)).isEqualTo(4);

        Response three = org.session().put("/api/organizer/events/" + event, eventBody(3, 10_000));
        assertThat(three.status()).isEqualTo(409);
        assertThat(three.field("error")).isEqualTo("capacity_below_occupied");
        assertThat(f.capacity(event)).isEqualTo(5);
        assertThat(org.session().put("/api/organizer/events/" + event, eventBody(4, 10_000)).status()).isEqualTo(200);
        assertThat(publicSeats(event)).isZero();
        assertThat(f.purchase(buyer, event, "0001").status()).isEqualTo(409);
        assertThat(org.session().put("/api/organizer/events/" + event, eventBody(6, 10_000)).status()).isEqualTo(200);
        assertThat(publicSeats(event)).isEqualTo(2);
    }

    @Test
    @DisplayName("[R06][R08] cartão nunca é persistido inteiro: só os 4 últimos dígitos no job")
    void fullCardIsNeverStored() {
        UUID event = f.publishedEvent(5);
        UUID ticket = UUID.fromString(f.purchase(f.participant(), event, "0003").field("ticketId"));
        assertThat(jdbc.queryForObject("select card_last4 from payment_jobs where ticket_id = ?", String.class, ticket))
                .isEqualTo("0003");
        String everything = jdbc.queryForObject("""
                select concat_ws('|', t.*::text, j.*::text) from tickets t join payment_jobs j on j.ticket_id = t.id
                 where t.id = ?""", String.class, ticket);
        assertThat(everything).doesNotContain(card("0003")).doesNotContainPattern("[0-9]{16}");
    }

    private int publicSeats(UUID event) {
        Response r = new BrowserSession(port).get("/api/public/events/" + event);
        return Integer.parseInt(r.field("availableSeats"));
    }

    private static String eventBody(int capacity, long priceCents) {
        String startsAt = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        return "{\"name\":\"Evento\",\"startsAt\":\"" + startsAt + "\",\"venue\":\"Local\",\"capacity\":" + capacity
                + ",\"priceCents\":" + priceCents + "}";
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> jsonList(String body) {
        return (List<Map<String, Object>>) (List<?>) JsonParserFactory.getJsonParser().parseList(body);
    }
}
