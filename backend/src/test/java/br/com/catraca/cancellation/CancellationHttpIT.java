package br.com.catraca.cancellation;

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
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.partner.PartnerClient;
import br.com.catraca.support.partner.PartnerClient.Reply;
import br.com.catraca.support.partner.PartnerFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Cancelamento pela rota HTTP real com ingressos reais dos dois canais e as features F01–F05
 * integradas (TASK-F06-004, TASK-F06-006, TASK-F06-007; TS-F06-002, TS-F06-004, TS-F06-006).
 * Perfil {@code test}: atrasos do gateway reduzidos (rápido 100–300 ms, lento 1–2 s), nunca
 * evidência dos tempos oficiais; o cenário oficial em tempo real é do avaliador (CT-F06-011/012).
 * Validações do implementador; a avaliação independente executa o contrato em outra sessão.
 */
@IntegrationTest
class CancellationHttpIT {

    private static final Duration SETTLE = Duration.ofSeconds(10);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;

    private PurchaseFixtures f;
    private PartnerClient api;
    private String key;
    private Account orgA;
    private Account orgB;
    private Account participant;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        api = new PartnerClient(port);
        key = new PartnerFixtures(jdbc).partner().key();
        orgA = f.organizer();
        orgB = f.organizer();
        participant = f.participant();
    }

    private Response cancel(BrowserSession session, Object eventId) {
        return session.post("/api/organizer/events/" + eventId + "/cancel", null);
    }

    private String[] buyWeb(UUID event, String last4) {
        Response r = f.purchase(participant, event, last4);
        assertThat(r.status()).as(r.body()).isEqualTo(202);
        return new String[] { r.field("ticketId"), r.field("code") };
    }

    private UUID buyApi(UUID event, String last4) {
        Reply r = api.purchase(key, event, "comprador@example.com", card(last4));
        assertThat(r.status()).as(r.body()).isEqualTo(202);
        return r.ticketId();
    }

    private Map<String, Object> ticket(Object id) {
        return jdbc.queryForMap("""
                select code, event_id, participant_id, partner_id, channel, price_cents, status, checked_in
                  from tickets where id = ?::uuid""", id.toString());
    }

    private String eventStatus(UUID event) {
        return jdbc.queryForObject("select status from events where id = ?", String.class, event);
    }

    private static String eventBody(String name, int capacity, long priceCents) {
        String startsAt = Instant.now().plus(20, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        return "{\"name\":\"" + name + "\",\"startsAt\":\"" + startsAt + "\",\"venue\":\"Sala\",\"capacity\":"
                + capacity + ",\"priceCents\":" + priceCents + "}";
    }

    private static void assertCheckIn(Response r, String outcome, String message) {
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.json()).containsEntry("outcome", outcome).containsEntry("message", message);
    }

    @Test
    @DisplayName("[TS-F06-002][CT-F06-001][CT-F06-002][CT-F06-005][CT-F06-009][AC-F06-001][AC-F06-002][AC-F06-007][AC-F06-011][XAC-F02-F06-001..003] cancelar: 200; some da vitrine e da API; PUT e publish 409 event_cancelled; repetir 409 not_cancellable; dados iguais")
    void cancelThenEverythingIsBlocked() {
        UUID event = f.publishedEvent(orgA.id(), 5, 5_000);
        assertThat(orgA.session().get("/api/public/events").body()).contains(event.toString());
        assertThat(api.events(key).event(event)).isNotNull();

        Response ok = cancel(orgA.session(), event);
        assertThat(ok.status()).as(ok.body()).isEqualTo(200);
        assertThat(ok.json()).containsExactlyInAnyOrderEntriesOf(
                Map.of("status", "cancelled", "pendingCancelled", 0, "confirmedRefunded", 0));
        Map<String, Object> afterCancel = jdbc.queryForMap("select * from events where id = ?", event);
        assertThat(afterCancel.get("cancelled_at")).isNotNull();

        // Vitrine e API (R02): ausente da lista, detalhe 404.
        assertThat(new BrowserSession(port).get("/api/public/events").body()).doesNotContain(event.toString());
        Response detail = new BrowserSession(port).get("/api/public/events/" + event);
        assertThat(detail.status()).isEqualTo(404);
        assertThat(detail.field("error")).isEqualTo("not_found");
        assertThat(api.events(key).event(event)).isNull();

        // Irreversível: edição (nome, preço, lotação) e republicação.
        for (String body : List.of(eventBody("Outro nome", 5, 5_000), eventBody("Evento", 5, 9_900),
                eventBody("Evento", 50, 5_000))) {
            Response put = orgA.session().put("/api/organizer/events/" + event, body);
            assertThat(put.status()).as(put.body()).isEqualTo(409);
            assertThat(put.field("error")).isEqualTo("event_cancelled");
        }
        Response publish = orgA.session().post("/api/organizer/events/" + event + "/publish", null);
        assertThat(publish.status()).isEqualTo(409);
        assertThat(publish.field("error")).isEqualTo("event_cancelled");
        Response again = cancel(orgA.session(), event);
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.field("error")).isEqualTo("not_cancellable");
        assertThat(jdbc.queryForMap("select * from events where id = ?", event)).isEqualTo(afterCancel);

        // A página de gestão continua acessível ao dono e mostra o status.
        Response own = orgA.session().get("/api/organizer/events/" + event);
        assertThat(own.status()).isEqualTo(200);
        assertThat(own.field("status")).isEqualTo("cancelled");
    }

    @Test
    @DisplayName("[TS-F06-002][CT-F06-005][CT-F06-011 passo 7][XAC-M-002][XAC-F04-F06-001] compra após cancelar: vitrine 404 event_not_available, API 404 {\"error\":\"event_not_available\"}; nenhum ingresso novo")
    void purchasesAfterCancelAreRejected() {
        UUID event = f.publishedEvent(orgA.id(), 1, 5_000);
        assertThat(cancel(orgA.session(), event).status()).isEqualTo(200);

        Response web = f.purchase(participant, event, "0001");
        assertThat(web.status()).as(web.body()).isEqualTo(404);
        assertThat(web.field("error")).isEqualTo("event_not_available");
        Reply viaApi = api.purchase(key, event, "comprador@example.com", card("0001"));
        assertThat(viaApi.status()).isEqualTo(404);
        assertThat(viaApi.object()).isEqualTo(Map.of("error", "event_not_available"));
        assertThat(f.tickets(event)).isZero();
        assertThat(f.jobs(event)).isZero();
    }

    @Test
    @DisplayName("[TS-F06-004][CT-F06-013][CT-F06-014][XAC-F03-F06-001][XAC-F03-F06-002][XAC-F03-F06-006][XAC-FND-F06-001] ingressos reais dos dois canais: confirmed -> refunded, pending -> cancelled, declined intacto; código e preço preservados; consultáveis na API e em Meus ingressos")
    void realTicketsFromBothChannels() {
        UUID event = f.publishedEvent(orgA.id(), 20, 7_500);
        String[] webConfirmed = buyWeb(event, "0001");
        UUID apiConfirmed = buyApi(event, "0001");
        String[] webDeclined = buyWeb(event, "0002");
        f.awaitStatus(UUID.fromString(webConfirmed[0]), "confirmed", SETTLE);
        f.awaitStatus(apiConfirmed, "confirmed", SETTLE);
        f.awaitStatus(UUID.fromString(webDeclined[0]), "declined", SETTLE);
        String[] webPending = buyWeb(event, "0003");
        UUID apiPending = buyApi(event, "0003");
        Map<String, Object> before = ticket(apiConfirmed);

        Response ok = cancel(orgA.session(), event);
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.json()).containsEntry("pendingCancelled", 2).containsEntry("confirmedRefunded", 2);

        assertThat(f.status(UUID.fromString(webConfirmed[0]))).isEqualTo("refunded");
        assertThat(f.status(apiConfirmed)).isEqualTo("refunded");
        assertThat(f.status(UUID.fromString(webDeclined[0]))).isEqualTo("declined");
        assertThat(f.status(UUID.fromString(webPending[0]))).isEqualTo("cancelled");
        assertThat(f.status(apiPending)).isEqualTo("cancelled");
        Map<String, Object> after = ticket(apiConfirmed);
        assertThat(after.get("code")).isEqualTo(before.get("code"));
        assertThat(after.get("price_cents")).isEqualTo(7_500L);
        assertThat(f.occupied(event)).isZero();

        // API de parceiros: ingressos continuam consultáveis com o status real.
        Reply refunded = api.ticket(key, apiConfirmed);
        assertThat(refunded.status()).isEqualTo(200);
        assertThat(refunded.object()).containsEntry("status", "refunded").containsEntry("checkedIn", false)
                .containsEntry("code", before.get("code")).containsEntry("eventId", event.toString());
        assertThat(api.ticket(key, apiPending).object()).containsEntry("status", "cancelled");

        // Meus ingressos: o participante continua vendo os seus, com o status novo.
        Response mine = participant.session().get("/api/me/tickets/" + webConfirmed[0]);
        assertThat(mine.status()).isEqualTo(200);
        assertThat(mine.json()).containsEntry("status", "refunded").containsEntry("code", webConfirmed[1]);
        assertThat(participant.session().get("/api/me/tickets/" + webPending[0]).field("status")).isEqualTo("cancelled");
        assertThat(participant.session().get("/api/me/tickets").body()).contains(webConfirmed[0], webPending[0],
                webDeclined[0]);
    }

    @Test
    @DisplayName("[TS-F06-004][CT-F06-011 passo 12][CT-F06-012][XAC-F03-F06-003][XAC-F03-F06-004][INV-007] respostas tardias (0003 aprova, 0004 recusa) depois do cancelamento: ingresso continua cancelled; job ignored_not_pending")
    void lateGatewayResponsesAreIgnored() {
        UUID event = f.publishedEvent(orgA.id(), 10, 5_000);
        String[] slowApprove = buyWeb(event, "0003");
        UUID slowDecline = buyApi(event, "0004");
        assertThat(f.status(UUID.fromString(slowApprove[0]))).isEqualTo("pending");
        assertThat(f.status(slowDecline)).isEqualTo("pending");

        assertThat(cancel(orgA.session(), event).json()).containsEntry("pendingCancelled", 2);

        PurchaseFixtures.await(() -> f.jobs(event) > 0 && Integer.valueOf(0).equals(jdbc.queryForObject("""
                select count(*) from payment_jobs j join tickets t on t.id = j.ticket_id
                 where t.event_id = ? and j.state <> 'done'""", Integer.class, event)), SETTLE, "jobs vencidos");
        assertThat(f.status(UUID.fromString(slowApprove[0]))).isEqualTo("cancelled");
        assertThat(f.status(slowDecline)).isEqualTo("cancelled");
        assertThat(jdbc.queryForList("""
                select j.result_note from payment_jobs j join tickets t on t.id = j.ticket_id where t.event_id = ?""",
                String.class, event)).containsOnly("ignored_not_pending");
        assertThat(f.occupied(event)).isZero();
        assertThat(eventStatus(event)).isEqualTo("cancelled");
    }

    @Test
    @DisplayName("[CT-F06-008][CT-F06-018][CT-F06-011 passo 11][AC-F06-010][XAC-F05-F06-001][XAC-F05-F06-002] check-in: usado vira refunded com checked_in; depois \"Evento cancelado\"; código de outro evento continua inválido; inexistente inválido")
    void checkInAfterCancel() {
        UUID event = f.publishedEvent(orgA.id(), 10, 5_000);
        UUID other = f.publishedEvent(orgA.id(), 10, 5_000);
        String[] used = buyWeb(event, "0001");
        String[] unused = buyWeb(event, "0001");
        String[] pending = buyWeb(event, "0003");
        String[] ofOther = buyWeb(other, "0001");
        f.awaitStatus(UUID.fromString(used[0]), "confirmed", SETTLE);
        f.awaitStatus(UUID.fromString(unused[0]), "confirmed", SETTLE);
        f.awaitStatus(UUID.fromString(ofOther[0]), "confirmed", SETTLE);
        String checkIns = "/api/organizer/events/" + event + "/check-ins";
        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"" + used[1] + "\"}"), "ENTRY_ALLOWED", "Entrada liberada");

        assertThat(cancel(orgA.session(), event).json()).containsEntry("confirmedRefunded", 2)
                .containsEntry("pendingCancelled", 1);
        assertThat(ticket(used[0])).containsEntry("status", "refunded").containsEntry("checked_in", true);
        assertThat(ticket(unused[0])).containsEntry("status", "refunded").containsEntry("checked_in", false);

        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"" + unused[1] + "\"}"), "EVENT_CANCELLED", "Evento cancelado");
        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"" + used[1] + "\"}"), "EVENT_CANCELLED", "Evento cancelado");
        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"" + pending[1] + "\"}"), "EVENT_CANCELLED", "Evento cancelado");
        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"" + ofOther[1] + "\"}"), "INVALID_FOR_EVENT",
                "Ingresso inválido para este evento");
        assertCheckIn(orgA.session().post(checkIns, "{\"code\":\"ZZZZZZZZ\"}"), "INVALID_FOR_EVENT",
                "Ingresso inválido para este evento");
        assertThat(ticket(unused[0]).get("checked_in")).as("nenhuma entrada nova").isEqualTo(false);
        // O ingresso usado continua visível na API com o histórico de check-in.
        assertThat(participant.session().get("/api/me/tickets/" + used[0]).json())
                .containsEntry("status", "refunded").containsEntry("checkedIn", true);
        // Dados do painel futuro (F07, R12): nada confirmado, pendente, nenhum check-in contável, receita 0.
        Map<String, Object> indicators = jdbc.queryForMap("""
                select count(*) filter (where status = 'confirmed') as confirmed,
                       count(*) filter (where status = 'pending') as pending,
                       count(*) filter (where status = 'confirmed' and checked_in) as check_ins,
                       coalesce(sum(price_cents) filter (where status = 'confirmed'), 0) as revenue,
                       count(*) filter (where status = 'refunded') as refunded
                  from tickets where event_id = ?""", event);
        assertThat(indicators).containsEntry("confirmed", 0L).containsEntry("pending", 0L)
                .containsEntry("check_ins", 0L).containsEntry("refunded", 2L);
        assertThat(((Number) indicators.get("revenue")).longValue()).isZero();
    }

    @Test
    @DisplayName("[TS-F06-006][CT-F06-006][CT-F06-007][AC-F06-008][AC-F06-009][XAC-F01-F06-001][R13] B -> 404, participante -> 403, visitante -> 401, chave de parceiro -> 401, id malformado -> 404, rascunho -> 409; nada muda")
    void authorization() {
        UUID event = f.publishedEvent(orgA.id(), 5, 5_000);
        String[] t = buyWeb(event, "0001");
        f.awaitStatus(UUID.fromString(t[0]), "confirmed", SETTLE);

        Response byB = cancel(orgB.session(), event);
        assertThat(byB.status()).isEqualTo(404);
        assertThat(byB.field("error")).isEqualTo("not_found");
        assertThat(cancel(orgB.session(), UUID.randomUUID()).body()).isEqualTo(byB.body());
        assertThat(cancel(participant.session(), event).status()).isEqualTo(403);
        assertThat(cancel(new BrowserSession(port), event).status()).isEqualTo(401);
        assertThat(new BrowserSession(port).post("/api/organizer/events/" + event + "/cancel", null, "X-Api-Key", key)
                .status()).as("a chave de parceiro não autentica rotas de organizador").isEqualTo(401);
        Reply partnerRoute = api.post("/api/partner/events/" + event + "/cancel", key, PartnerClient.JSON, "{}");
        assertThat(partnerRoute.status()).as("não existe cancelamento na API de parceiros").isIn(404, 405);
        // organizerId no corpo é ignorado: o dono vem da sessão.
        assertThat(orgB.session().post("/api/organizer/events/" + event + "/cancel",
                "{\"organizerId\":\"" + orgA.id() + "\"}").status()).isEqualTo(404);
        assertThat(cancel(orgA.session(), "nao-e-uuid").status()).isEqualTo(404);

        assertThat(eventStatus(event)).isEqualTo("published");
        assertThat(f.status(UUID.fromString(t[0]))).isEqualTo("confirmed");

        Response draft = orgA.session().post("/api/organizer/events", eventBody("Rascunho", 5, 5_000));
        assertThat(draft.status()).isEqualTo(201);
        Response draftCancel = cancel(orgA.session(), draft.field("id"));
        assertThat(draftCancel.status()).isEqualTo(409);
        assertThat(draftCancel.field("error")).isEqualTo("not_cancellable");
        assertThat(eventStatus(UUID.fromString(draft.field("id")))).isEqualTo("draft");

        // O dono ainda cancela normalmente depois das tentativas negadas.
        assertThat(cancel(orgA.session(), event).status()).isEqualTo(200);
    }
}
