package br.com.catraca.dashboard;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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
 * Painel pela rota HTTP real com compras, pagamentos, check-ins e cancelamentos reais de F01–F06
 * (TASK-F07-004, TASK-F07-007; TS-F07-005; CP-F07-03, CP-F07-04). Perfil {@code test}: atrasos do
 * gateway reduzidos (rápido 100–300 ms, lento 1–2 s), nunca evidência dos tempos oficiais. Cada
 * leitura do painel é comparada com os status efetivamente gravados. Validações do implementador;
 * a avaliação independente executa o contrato (CT-F07-001..017) em outra sessão.
 */
@IntegrationTest
class DashboardHttpIT {

    private static final Duration SETTLE = Duration.ofSeconds(10);
    private static final List<String> FIELDS =
            List.of("confirmed", "pending", "checkIns", "availableSeats", "revenueCents", "refunded");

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

    // ---- apoio -------------------------------------------------------------------------------

    /** Indicadores na ordem do contrato: Confirmados / Pendentes / Check-ins / Vagas / Receita / Estornados. */
    private record M(long confirmed, long pending, long checkIns, long available, long revenue, long refunded) {
    }

    private Response dash(BrowserSession session, Object event) {
        return session.get("/api/organizer/events/" + event + "/dashboard");
    }

    private M dash(UUID event) {
        Response r = dash(orgA.session(), event);
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        Map<String, Object> json = r.json();
        assertThat(json).containsOnlyKeys(FIELDS);
        return new M(n(json, "confirmed"), n(json, "pending"), n(json, "checkIns"), n(json, "availableSeats"),
                n(json, "revenueCents"), n(json, "refunded"));
    }

    private static long n(Map<String, Object> json, String field) {
        return ((Number) json.get(field)).longValue();
    }

    /** Os mesmos seis números calculados direto dos status gravados (referência para comparação em repouso). */
    private M persisted(UUID event) {
        return jdbc.queryForObject("""
                select count(*) filter (where t.status = 'confirmed'),
                       count(*) filter (where t.status = 'pending'),
                       count(*) filter (where t.status = 'confirmed' and t.checked_in),
                       case when e.status = 'cancelled' then 0
                            else e.capacity - count(t.id) filter (where t.status in ('pending','confirmed')) end,
                       coalesce(sum(t.price_cents) filter (where t.status = 'confirmed'), 0),
                       count(*) filter (where t.status = 'refunded')
                  from events e left join tickets t on t.event_id = e.id
                 where e.id = ? group by e.id, e.status, e.capacity""",
                (rs, i) -> new M(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5),
                        rs.getLong(6)), event);
    }

    private M dashMatchingDatabase(UUID event) {
        M m = dash(event);
        assertThat(m).as("painel = status gravados").isEqualTo(persisted(event));
        return m;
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

    private String code(Object ticketId) {
        return jdbc.queryForObject("select code from tickets where id = ?::uuid", String.class, ticketId.toString());
    }

    private void await(Object ticketId, String status) {
        f.awaitStatus(UUID.fromString(ticketId.toString()), status, SETTLE);
    }

    private Response edit(UUID event, int capacity, long priceCents) {
        String startsAt = Instant.now().plus(20, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        return orgA.session().put("/api/organizer/events/" + event, "{\"name\":\"Evento\",\"startsAt\":\"" + startsAt
                + "\",\"venue\":\"Sala\",\"capacity\":" + capacity + ",\"priceCents\":" + priceCents + "}");
    }

    private Response checkIn(UUID event, String code) {
        return orgA.session().post("/api/organizer/events/" + event + "/check-ins", "{\"code\":\"" + code + "\"}");
    }

    private void assertCheckIn(UUID event, String code, String message) {
        Response r = checkIn(event, code);
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.field("message")).isEqualTo(message);
    }

    private Response cancel(UUID event) {
        return orgA.session().post("/api/organizer/events/" + event + "/cancel", null);
    }

    private long storefrontSeats(UUID event) {
        Response r = new BrowserSession(port).get("/api/public/events/" + event);
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        return Long.parseLong(r.field("availableSeats"));
    }

    private long partnerSeats(UUID event) {
        return ((Number) api.events(key).event(event).get("availableSeats")).longValue();
    }

    // ---- segurança (R13) ---------------------------------------------------------------------

    @Test
    @DisplayName("[TS-F07-005][CT-F07-006][AC-F07-013][XAC-F01-F07-001][R13] só o dono lê: B 404, participante 403, visitante 401, chave de parceiro 401; id malformado 404; sem dados de comprador")
    void onlyTheOwnerReadsTheDashboard() {
        UUID event = f.publishedEvent(orgA.id(), 5, 10_000);
        buyWeb(event, "0001");

        Response own = dash(orgA.session(), event);
        assertThat(own.status()).isEqualTo(200);
        assertThat(own.json()).containsOnlyKeys(FIELDS);
        assertThat(own.body()).doesNotContain("@", "participant", "buyer", "code", "email");

        Response other = dash(orgB.session(), event);
        assertThat(other.status()).isEqualTo(404);
        assertThat(other.field("error")).isEqualTo("not_found");
        assertThat(other.body()).doesNotContain("confirmed", "revenue");

        assertThat(dash(participant.session(), event).status()).isEqualTo(403);
        assertThat(dash(new BrowserSession(port), event).status()).isEqualTo(401);
        Reply withKey = api.get("/api/organizer/events/" + event + "/dashboard", key);
        assertThat(withKey.status()).isEqualTo(401);
        assertThat(withKey.body()).doesNotContain("revenue");

        for (String id : List.of("nao-e-uuid", "1-1-1-1-1", UUID.randomUUID().toString())) {
            Response r = dash(orgA.session(), id);
            assertThat(r.status()).as(id).isEqualTo(404);
            assertThat(r.field("error")).isEqualTo("not_found");
        }
    }

    @Test
    @DisplayName("[TS-F07-005][AC-F07-016] resposta não pode ser guardada em cache (Cache-Control no-store)")
    void responseIsNotCached() throws IOException, InterruptedException {
        UUID event = f.publishedEvent(orgA.id(), 5, 10_000);
        String session = orgA.session().sessionId().orElseThrow();
        HttpResponse<String> r = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/organizer/events/" + event
                        + "/dashboard")).header("Cookie", "JSESSIONID=" + session).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(r.statusCode()).isEqualTo(200);
        assertThat(r.headers().allValues("Cache-Control")).anySatisfy(v -> assertThat(v).contains("no-store"));
    }

    // ---- fluxos reais ------------------------------------------------------------------------

    @Test
    @DisplayName("[TS-F07-005][XAC-F03-F07-002][AC-F07-003][AC-F07-006] pendente ocupa vaga sem receita; confirmação muda a classe, não a ocupação; recusa libera a vaga")
    void pendingConfirmationAndDecline() {
        UUID event = f.publishedEvent(orgA.id(), 2, 10_000);
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 2, 0, 0));

        UUID slow = buyApi(event, "0003");
        assertThat(dash(event)).isEqualTo(new M(0, 1, 0, 1, 0, 0));
        await(slow, "confirmed");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(1, 0, 0, 1, 10_000, 0));

        String[] declining = buyWeb(event, "0004");
        assertThat(dash(event)).isEqualTo(new M(1, 1, 0, 0, 10_000, 0));
        await(declining[0], "declined");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(1, 0, 0, 1, 10_000, 0));
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-010][CT-F07-013][CT-F07-015][CT-F07-016][XAC-F03-F07-001][XAC-F03-F07-003][XAC-F05-F07-001][XAC-F02-F07-001][XAC-M-003] fluxo E1: R$ 350,00 com preço histórico nos dois canais; check-in só muda Check-ins; vagas iguais às da vitrine e da API")
    void officialFlowE1() {
        UUID event = f.publishedEvent(orgA.id(), 2, 10_000);
        String[] c1 = buyWeb(event, "0001");
        await(c1[0], "confirmed");
        UUID declining = buyApi(event, "0004");
        assertThat(dash(event)).isEqualTo(new M(1, 1, 0, 0, 10_000, 0));
        assertThat(api.purchase(key, event, "outro@example.com", card("0001")).status()).isEqualTo(409);
        assertThat(f.purchase(participant, event, "0001").status()).isEqualTo(409);
        assertThat(dash(event)).isEqualTo(new M(1, 1, 0, 0, 10_000, 0));
        await(declining, "declined");
        assertThat(dash(event)).isEqualTo(new M(1, 0, 0, 1, 10_000, 0));

        UUID second = buyApi(event, "0001");
        await(second, "confirmed");
        Response below = edit(event, 1, 10_000);
        assertThat(below.status()).isEqualTo(409);
        assertThat(below.field("error")).isEqualTo("capacity_below_occupied");
        assertThat(dash(event)).isEqualTo(new M(2, 0, 0, 0, 20_000, 0));

        assertThat(edit(event, 2, 15_000).status()).isEqualTo(200);
        assertThat(dash(event)).as("preço atual não muda a receita").isEqualTo(new M(2, 0, 0, 0, 20_000, 0));
        assertThat(edit(event, 3, 15_000).status()).isEqualTo(200);
        assertThat(dash(event)).as("lotação muda só as vagas").isEqualTo(new M(2, 0, 0, 1, 20_000, 0));
        assertThat(storefrontSeats(event)).isEqualTo(1);
        assertThat(partnerSeats(event)).isEqualTo(1);

        UUID third = buyApi(event, "0001");
        await(third, "confirmed");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(3, 0, 0, 0, 35_000, 0));
        assertThat(storefrontSeats(event)).isEqualTo(0);
        assertThat(partnerSeats(event)).isEqualTo(0);

        // Passo 10 do fluxo oficial: só Check-ins muda.
        assertCheckIn(event, c1[1], "Entrada liberada");
        assertCheckIn(event, c1[1], "Ingresso já utilizado");
        assertCheckIn(event, code(declining), "Ingresso não confirmado");
        assertCheckIn(event, "ZZZZZZZZ", "Ingresso inválido para este evento");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(3, 0, 1, 0, 35_000, 0));

        // Código de outro evento do mesmo organizador também não mexe nos números.
        UUID otherEvent = f.publishedEvent(orgA.id(), 2, 10_000);
        String[] foreign = buyWeb(otherEvent, "0001");
        await(foreign[0], "confirmed");
        assertCheckIn(event, foreign[1], "Ingresso inválido para este evento");
        assertThat(dash(event)).isEqualTo(new M(3, 0, 1, 0, 35_000, 0));
        assertThat(dash(otherEvent)).isEqualTo(new M(1, 0, 0, 1, 10_000, 0));

        // Novo preço sem nova compra: receita intacta (INV-008).
        assertThat(edit(event, 3, 20_000).status()).isEqualTo(200);
        assertThat(dash(event)).isEqualTo(new M(3, 0, 1, 0, 35_000, 0));
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-013][XAC-F02-F07-001] lotação 5 com 2 compras, aumentada para 8: vagas 6")
    void capacityEditMovesOnlySeats() {
        UUID event = f.publishedEvent(orgA.id(), 5, 10_000);
        await(buyWeb(event, "0001")[0], "confirmed");
        await(buyApi(event, "0001"), "confirmed");
        assertThat(dash(event)).isEqualTo(new M(2, 0, 0, 3, 20_000, 0));
        assertThat(edit(event, 8, 10_000).status()).isEqualTo(200);
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(2, 0, 0, 6, 20_000, 0));
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-015][CT-F07-016][XAC-F03-F07-003][XAC-M-003] vitrine, API e painel mostram as mesmas vagas, antes e depois dos pagamentos")
    void sameSeatsEverywhere() {
        UUID event = f.publishedEvent(orgA.id(), 6, 10_000);
        String[] web1 = buyWeb(event, "0001");
        UUID apiSlow = buyApi(event, "0003");
        String[] web2 = buyWeb(event, "0002");
        long panel = dash(event).available();
        assertThat(panel).isEqualTo(storefrontSeats(event)).isEqualTo(partnerSeats(event));

        await(web1[0], "confirmed");
        await(apiSlow, "confirmed");
        await(web2[0], "declined");
        M after = dashMatchingDatabase(event);
        assertThat(after).isEqualTo(new M(2, 0, 0, 4, 20_000, 0));
        assertThat(after.available()).isEqualTo(storefrontSeats(event)).isEqualTo(partnerSeats(event));
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-011a][XAC-F06-F07-001][R11] E3: cancelar com 1 confirmado e 1 pendente: 0/0/0/0/0/1; a aprovação tardia não restaura receita")
    void cancellationWithLateApproval() {
        UUID event = f.publishedEvent(orgA.id(), 5, 5_000);
        UUID t5 = buyApi(event, "0003");
        UUID t6 = buyApi(event, "0001");
        await(t6, "confirmed");
        assertThat(dash(event)).isEqualTo(new M(1, 1, 0, 3, 5_000, 0));

        assertThat(cancel(event).status()).isEqualTo(200);
        assertThat(f.status(t5)).isEqualTo("cancelled");
        assertThat(f.status(t6)).isEqualTo("refunded");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 0, 0, 1));
        assertCheckIn(event, code(t6), "Evento cancelado");

        awaitJobProcessed(t5);
        assertThat(f.status(t5)).isEqualTo("cancelled");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 0, 0, 1));
    }

    @Test
    @DisplayName("[TS-F07-005][XAC-F06-F07-001][R11] cancelar antes de uma recusa tardia (0004): nada volta, estornados não sobem")
    void cancellationWithLateDecline() {
        UUID event = f.publishedEvent(orgA.id(), 5, 5_000);
        UUID slow = buyApi(event, "0004");
        assertThat(cancel(event).status()).isEqualTo(200);
        awaitJobProcessed(slow);
        assertThat(f.status(slow)).isEqualTo("cancelled");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 0, 0, 0));
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-011b][XAC-F06-F07-001] cenário R$ 350,00 + 1 pendente, cancelado: 0/0/0/0/0/3; recusados e cancelados não são estornados")
    void cancellationOfTheR350Scenario() {
        UUID event = f.publishedEvent(orgA.id(), 5, 10_000);
        await(buyWeb(event, "0001")[0], "confirmed");
        await(buyApi(event, "0001"), "confirmed");
        assertThat(edit(event, 5, 15_000).status()).isEqualTo(200);
        UUID apiThird = buyApi(event, "0001");
        await(apiThird, "confirmed");
        await(buyWeb(event, "0002")[0], "declined");
        assertCheckIn(event, code(apiThird), "Entrada liberada");
        buyApi(event, "0003");
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(3, 1, 1, 1, 35_000, 0));

        assertThat(cancel(event).status()).isEqualTo(200);
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 0, 0, 3));
        assertThat(jdbc.queryForObject("select count(*) from tickets where event_id = ? and status in ('declined','cancelled')",
                Integer.class, event)).isEqualTo(2);
    }

    @Test
    @DisplayName("[TS-F07-005][CT-F07-012][XAC-M-004] ingresso com check-in depois estornado: Check-ins 0, Receita 0, Estornados 1; o painel continua acessível")
    void refundedCheckInDoesNotCount() {
        UUID event = f.publishedEvent(orgA.id(), 3, 10_000);
        String[] t = buyWeb(event, "0001");
        await(t[0], "confirmed");
        assertCheckIn(event, t[1], "Entrada liberada");
        assertThat(dash(event)).isEqualTo(new M(1, 0, 1, 2, 10_000, 0));

        assertThat(cancel(event).status()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select checked_in from tickets where id = ?::uuid", Boolean.class, t[0]))
                .as("check-in preservado como histórico").isTrue();
        assertThat(dashMatchingDatabase(event)).isEqualTo(new M(0, 0, 0, 0, 0, 1));
        assertThat(cancel(event).status()).as("cancelar de novo").isEqualTo(409);
        assertThat(dash(event)).isEqualTo(new M(0, 0, 0, 0, 0, 1));
        assertThat(dash(orgB.session(), event).status()).isEqualTo(404);
    }

    /** Espera o job de pagamento do ingresso terminar (resposta tardia já aplicada ou ignorada). */
    private void awaitJobProcessed(UUID ticketId) {
        PurchaseFixtures.await(() -> Boolean.TRUE.equals(jdbc.queryForObject(
                "select state <> 'scheduled' from payment_jobs where ticket_id = ?", Boolean.class, ticketId)),
                SETTLE, "job do ingresso " + ticketId + " processado");
    }
}
