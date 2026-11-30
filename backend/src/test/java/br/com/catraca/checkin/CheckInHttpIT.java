package br.com.catraca.checkin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Check-in pela rota HTTP real com ingressos reais da vitrine (TASK-F05-005, TASK-F05-007;
 * TS-F05-002, TS-F05-004): sessões, CSRF e prefixo de segurança da F01, posse da F02 e compra e
 * pagamento assíncrono da F03 (perfil {@code test}, atrasos reduzidos). Validações do
 * implementador; a avaliação independente executa o contrato em outra sessão.
 */
@IntegrationTest
class CheckInHttpIT {

    private static final Duration CONFIRMATION = Duration.ofSeconds(10);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;

    private PurchaseFixtures f;
    private Account orgA;
    private Account orgB;
    private Account participant;
    private UUID eventX;
    private UUID eventY;
    private UUID eventZ;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        orgA = f.organizer();
        orgB = f.organizer();
        participant = f.participant();
        eventX = f.publishedEvent(orgA.id(), 10, 15_000);
        eventY = f.publishedEvent(orgA.id(), 10, 10_000);
        eventZ = f.publishedEvent(orgB.id(), 10, 10_000);
    }

    private Response checkIn(BrowserSession session, UUID eventId, String code) {
        return checkInRaw(session, eventId.toString(), "{\"code\":\"" + code + "\"}");
    }

    private Response checkInRaw(BrowserSession session, String eventId, String body) {
        return session.post("/api/organizer/events/" + eventId + "/check-ins", body);
    }

    /** Compra real pela vitrine; devolve {ticketId, code}. */
    private String[] buy(UUID eventId, String last4) {
        Response r = f.purchase(participant, eventId, last4);
        assertThat(r.status()).isEqualTo(202);
        return new String[] { r.field("ticketId"), r.field("code") };
    }

    private Map<String, Object> row(String ticketId) {
        return jdbc.queryForMap("""
                select code, event_id, participant_id, channel, price_cents, status, checked_in, checked_in_at
                  from tickets where id = ?::uuid""", ticketId);
    }

    private static void assertOutcome(Response r, String outcome, String message) {
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.json()).containsExactlyInAnyOrderEntriesOf(Map.of("outcome", outcome, "message", message));
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-001][CT-F05-006][XAC-F03-F05-003] compra real confirmada: \"Entrada liberada\" uma vez, depois \"Ingresso já utilizado\"; status, código, preço e ocupação iguais")
    void realConfirmedTicketEntersOnce() {
        String[] t = buy(eventX, "0001");
        f.awaitStatus(UUID.fromString(t[0]), "confirmed", CONFIRMATION);
        Map<String, Object> before = row(t[0]);
        int occupied = f.occupied(eventX);
        assertThat(before.get("checked_in")).isEqualTo(false);

        assertOutcome(checkIn(orgA.session(), eventX, t[1]), "ENTRY_ALLOWED", "Entrada liberada");
        Map<String, Object> after = row(t[0]);
        assertThat(after.get("checked_in")).isEqualTo(true);
        assertThat(after.get("status")).isEqualTo("confirmed");
        assertThat(after.get("code")).isEqualTo(t[1]);
        assertThat(after.get("price_cents")).isEqualTo(15_000L);
        assertThat(f.occupied(eventX)).isEqualTo(occupied);

        assertOutcome(checkIn(orgA.session(), eventX, t[1]), "ALREADY_USED", "Ingresso já utilizado");
        assertThat(row(t[0])).as("a reutilização não muda nada").isEqualTo(after);

        // CAP-F05-002: o participante (e qualquer leitor de TicketQueries) vê checkedIn=true.
        Response mine = participant.session().get("/api/me/tickets/" + t[0]);
        assertThat(mine.json()).containsEntry("checkedIn", true).containsEntry("status", "confirmed");
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-002] código inexistente (ZZZZZZZZ e minúsculas com espaços): \"Ingresso inválido para este evento\"")
    void unknownCode() {
        assertOutcome(checkIn(orgA.session(), eventX, "ZZZZZZZZ"), "INVALID_FOR_EVENT", "Ingresso inválido para este evento");
        assertOutcome(checkIn(orgA.session(), eventX, " k7q2m9xa "), "INVALID_FOR_EVENT", "Ingresso inválido para este evento");
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-003][XAC-F02-F05-001][XAC-F03-F05-004] ingresso real confirmado de X usado em Y (mesmo dono): inválido e não marcado")
    void ticketOfAnotherEvent() {
        String[] t = buy(eventX, "0001");
        f.awaitStatus(UUID.fromString(t[0]), "confirmed", CONFIRMATION);
        assertOutcome(checkIn(orgA.session(), eventY, t[1]), "INVALID_FOR_EVENT", "Ingresso inválido para este evento");
        assertThat(row(t[0]).get("checked_in")).isEqualTo(false);
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-005][XAC-F03-F05-001][XAC-F03-F05-002] pendente (0003) e recusado (0002) reais: \"Ingresso não confirmado\", nada muda")
    void pendingAndDeclined() {
        String[] pending = buy(eventX, "0003");
        Map<String, Object> pendingBefore = row(pending[0]);
        assertThat(pendingBefore.get("status")).isEqualTo("pending");
        assertOutcome(checkIn(orgA.session(), eventX, pending[1]), "NOT_CONFIRMED", "Ingresso não confirmado");
        assertThat(row(pending[0])).isEqualTo(pendingBefore);

        String[] declined = buy(eventX, "0002");
        f.awaitStatus(UUID.fromString(declined[0]), "declined", CONFIRMATION);
        Map<String, Object> declinedBefore = row(declined[0]);
        assertOutcome(checkIn(orgA.session(), eventX, declined[1]), "NOT_CONFIRMED", "Ingresso não confirmado");
        assertThat(row(declined[0])).isEqualTo(declinedBefore);

        // O pendente confirmado depois (0003, lento) entra normalmente: nenhuma decisão foi "guardada".
        f.awaitStatus(UUID.fromString(pending[0]), "confirmed", CONFIRMATION);
        assertOutcome(checkIn(orgA.session(), eventX, pending[1]), "ENTRY_ALLOWED", "Entrada liberada");
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-004] evento cancelado por fixture com ingresso real estornado: \"Evento cancelado\"")
    void cancelledEventFixture() {
        String[] t = buy(eventX, "0001");
        f.awaitStatus(UUID.fromString(t[0]), "confirmed", CONFIRMATION);
        // Fixture do contrato (CT-F05-004): o cancelamento real é da F06.
        jdbc.update("update events set status = 'cancelled', cancelled_at = now() where id = ?", eventX);
        jdbc.update("update tickets set status = 'refunded', status_changed_at = now() where id = ?::uuid", t[0]);
        assertOutcome(checkIn(orgA.session(), eventX, t[1]), "EVENT_CANCELLED", "Evento cancelado");
        assertOutcome(checkIn(orgA.session(), eventX, "ZZZZZZZZ"), "INVALID_FOR_EVENT", "Ingresso inválido para este evento");
        assertThat(row(t[0]).get("checked_in")).isEqualTo(false);
    }

    @Test
    @DisplayName("[TS-F05-004][CT-F05-009][XAC-F01-F05-001][AC-F05-010][AC-F05-011] B -> 404, participante -> 403, visitante -> 401; nada muda")
    void isolation() {
        String[] t = buy(eventX, "0001");
        f.awaitStatus(UUID.fromString(t[0]), "confirmed", CONFIRMATION);
        Map<String, Object> before = row(t[0]);

        Response byB = checkIn(orgB.session(), eventX, t[1]);
        assertThat(byB.status()).isEqualTo(404);
        assertThat(byB.json()).containsEntry("error", "not_found").doesNotContainKey("outcome");
        assertThat(byB.body()).doesNotContain("Ingresso", "Entrada", t[1]);
        Response byBUnknown = checkIn(orgB.session(), eventX, "ZZZZZZZZ");
        assertThat(byBUnknown.status()).as("mesma resposta com código inexistente: nada se revela").isEqualTo(404);
        assertThat(byBUnknown.body()).isEqualTo(byB.body());

        assertThat(checkIn(orgA.session(), eventZ, "ZZZZZZZZ").status()).as("A no evento de B").isEqualTo(404);
        assertThat(checkIn(participant.session(), eventX, t[1]).status()).isEqualTo(403);
        assertThat(checkIn(new BrowserSession(port), eventX, t[1]).status()).isEqualTo(401);

        assertThat(row(t[0])).isEqualTo(before);
        // Depois de tudo, o dono ainda faz o check-in legítimo.
        assertOutcome(checkIn(orgA.session(), eventX, t[1]), "ENTRY_ALLOWED", "Entrada liberada");
    }

    @Test
    @DisplayName("[TS-F05-004] organizerId, status e checkedIn no corpo são ignorados; dono vem da sessão")
    void bodyCannotChooseTheActor() {
        String[] t = buy(eventX, "0003");
        String forged = "{\"code\":\"" + t[1] + "\",\"organizerId\":\"" + orgA.id()
                + "\",\"status\":\"confirmed\",\"checkedIn\":false}";
        assertThat(checkInRaw(orgB.session(), eventX.toString(), forged).status()).isEqualTo(404);
        Response own = checkInRaw(orgA.session(), eventX.toString(), forged);
        assertOutcome(own, "NOT_CONFIRMED", "Ingresso não confirmado");
        assertThat(row(t[0]).get("status")).isEqualTo("pending");
        assertThat(row(t[0]).get("checked_in")).isEqualTo(false);
    }

    @Test
    @DisplayName("[TS-F05-004] id de evento malformado ou inexistente -> 404; código vazio, ausente, não texto ou > 32 -> 422")
    void invalidRequests() {
        assertThat(checkInRaw(orgA.session(), "nao-e-uuid", "{\"code\":\"ZZZZZZZZ\"}").status()).isEqualTo(404);
        assertThat(checkIn(orgA.session(), UUID.randomUUID(), "ZZZZZZZZ").status()).isEqualTo(404);
        for (String body : new String[] { "{}", "{\"code\":\"   \"}", "{\"code\":123}", "{\"code\":null}",
                "{\"code\":\"" + "A".repeat(33) + "\"}", "[]", "nao-json" }) {
            Response r = checkInRaw(orgA.session(), eventX.toString(), body);
            assertThat(r.status()).as(body).isEqualTo(422);
            assertThat(r.json()).as(body).containsEntry("error", "invalid_request");
        }
    }
}
