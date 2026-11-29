package br.com.catraca.partnerapi;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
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
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.partner.PartnerClient;
import br.com.catraca.support.partner.PartnerClient.Reply;
import br.com.catraca.support.partner.PartnerFixtures;
import br.com.catraca.support.partner.PartnerFixtures.TestPartner;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Contrato HTTP fixo da API de parceiros (F04 spec §20), verificado literalmente contra o servidor
 * real e o PostgreSQL dos gates: rotas, chaves exatas, tipos, status, códigos, corpo de erro
 * byte a byte e precedência 401 → 422 → 404 → 409 (TS-F04-001, TS-F04-002, TS-F04-004). Validação
 * do implementador; a avaliação independente executa o contrato (CT-F04-*) no ambiente em
 * containers. Perfil {@code test}: os atrasos do gateway são reduzidos.
 */
@IntegrationTest
class PartnerApiContractIT {

    private static final String UNAUTHORIZED = "{\"error\":\"unauthorized\"}";
    private static final String INVALID_REQUEST = "{\"error\":\"invalid_request\"}";
    private static final String EVENT_NOT_AVAILABLE = "{\"error\":\"event_not_available\"}";
    private static final String SOLD_OUT = "{\"error\":\"sold_out\"}";
    private static final String TICKET_NOT_FOUND = "{\"error\":\"ticket_not_found\"}";
    private static final Duration GATEWAY = Duration.ofSeconds(10);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;

    private PurchaseFixtures f;
    private PartnerClient api;
    private TestPartner partner;
    private String key;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        api = new PartnerClient(port);
        partner = new PartnerFixtures(jdbc).partner();
        key = partner.key();
    }

    private UUID event(int capacity) {
        return f.publishedEvent(capacity);
    }

    private UUID event(String status, int capacity) {
        return f.fixtures().event(f.fixtures().user("organizer"), status, capacity, 10_000);
    }

    private Reply buy(UUID event, String last4) {
        return api.purchase(key, event, "comprador@example.com", card(last4));
    }

    private UUID soldOutEvent() {
        UUID event = event(1);
        assertThat(buy(event, "0001").status()).isEqualTo(202);
        return event;
    }

    // ------------------------------------------------------------------ listagem

    @Test
    @DisplayName("[TS-F04-001][CT-F04-001][CT-F04-011] listagem: 200, array na raiz, chaves exatas e tipos do contrato")
    void listingHasExactKeysAndTypes() {
        UUID event = event(5);

        Reply r = api.events(key);

        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.contentType()).startsWith("application/json");
        assertThat(r.body()).startsWith("[");
        Map<String, Object> item = r.event(event);
        assertThat(item).as("evento publicado listado").isNotNull();
        assertThat(item.keySet()).containsExactlyInAnyOrder("id", "name", "startsAt", "priceCents", "availableSeats");
        assertThat(item.get("id")).isEqualTo(event.toString());
        assertThat(item.get("name")).isInstanceOf(String.class).isEqualTo("Evento");
        assertThat(item.get("priceCents")).isInstanceOf(Number.class).isNotInstanceOf(Double.class);
        assertThat(((Number) item.get("priceCents")).longValue()).isEqualTo(10_000L);
        assertThat(item.get("availableSeats")).isInstanceOf(Number.class).isNotInstanceOf(Double.class);
        assertThat(((Number) item.get("availableSeats")).intValue()).isEqualTo(5);
        assertThat(item.get("startsAt")).isInstanceOf(String.class);
        String startsAt = (String) item.get("startsAt");
        assertThat(startsAt).as("ISO-8601 com deslocamento explícito")
                .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:\\d{2})");
        Timestamp db = jdbc.queryForObject("select starts_at from events where id = ?", Timestamp.class, event);
        assertThat(OffsetDateTime.parse(startsAt).toInstant()).isEqualTo(db.toInstant());
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-002] listagem: mesmo conjunto e mesmas vagas da vitrine; esgotado listado com 0; rascunho e cancelado ausentes")
    void listingMatchesStorefront() {
        UUID draft = event("draft", 5);
        UUID cancelled = event("cancelled", 5);
        UUID open = event(5);
        UUID soldOut = soldOutEvent();
        // As duas leituras abaixo comparam todos os eventos do banco de teste. Um ingresso pending
        // deixado por outro teste pode ser recusado pelo gateway entre elas e liberar a vaga só na
        // segunda leitura; por isso esperamos o gateway processar todos os pagamentos agendados antes
        // (CHG-007). Ingressos pending criados direto por fixtures, sem pagamento agendado, não mudam.
        PurchaseFixtures.await(
                () -> jdbc.queryForObject("select count(*) from payment_jobs where state = 'scheduled'",
                        Long.class) == 0L,
                GATEWAY, "nenhum pagamento agendado antes de comparar as listagens");

        Reply partnerList = api.events(key);
        List<Object> publicList = JsonParserFactory.getJsonParser()
                .parseList(new BrowserSession(port).get("/api/public/events").body());

        assertThat(partnerList.event(draft)).isNull();
        assertThat(partnerList.event(cancelled)).isNull();
        assertThat(partnerList.event(open).get("availableSeats")).isEqualTo(5);
        assertThat(partnerList.event(soldOut).get("availableSeats")).isEqualTo(0);
        assertThat(seatsById(partnerList.array())).isEqualTo(seatsById(publicList));
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, Object> seatsById(List<Object> list) {
        Map<Object, Object> seats = new LinkedHashMap<>();
        list.forEach(o -> {
            Map<String, Object> e = (Map<String, Object>) o;
            seats.put(e.get("id"), e.get("availableSeats"));
        });
        return seats;
    }

    // ------------------------------------------------------------------ compra e consulta

    @Test
    @DisplayName("[TS-F04-001][CT-F04-003][CT-F04-011] compra aceita: 202 com exatamente ticketId, code, status=pending; ingresso do parceiro, sem participante")
    void purchaseAccepted() {
        UUID event = event(5);

        Reply r = api.purchase(key, event, "ana@example.com", card("0001"));

        assertThat(r.status()).as(r.body()).isEqualTo(202);
        assertThat(r.object().keySet()).containsExactlyInAnyOrder("ticketId", "code", "status");
        assertThat(r.field("status")).isEqualTo("pending");
        assertThat(r.object().get("code")).isInstanceOf(String.class);
        assertThat(r.object().get("ticketId")).isInstanceOf(String.class);
        Map<String, Object> row = jdbc.queryForMap(
                "select channel, participant_id, partner_id, buyer_email, status, code from tickets where id = ?",
                r.ticketId());
        assertThat(row).containsEntry("channel", "partner").containsEntry("partner_id", partner.id())
                .containsEntry("buyer_email", "ana@example.com").containsEntry("status", "pending")
                .containsEntry("code", r.field("code"));
        assertThat(row.get("participant_id")).isNull();
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-004][CT-F04-011] consulta: chaves exatas, pending e depois confirmed, checkedIn=false")
    void ticketLookup() {
        UUID event = event(5);
        UUID ticket = buy(event, "0001").ticketId();

        Reply first = api.ticket(key, ticket);
        assertThat(first.status()).as(first.body()).isEqualTo(200);
        assertThat(first.object().keySet()).containsExactlyInAnyOrder("ticketId", "code", "eventId", "status",
                "checkedIn");
        assertThat(first.field("ticketId")).isEqualTo(ticket.toString());
        assertThat(first.field("eventId")).isEqualTo(event.toString());
        assertThat(first.object().get("checkedIn")).isEqualTo(Boolean.FALSE);

        PurchaseFixtures.await(() -> "confirmed".equals(api.ticket(key, ticket).field("status")), GATEWAY,
                "ingresso confirmado pela consulta da API");
        Reply later = api.ticket(key, ticket);
        assertThat(later.field("status")).isEqualTo("confirmed");
        assertThat(later.object().get("checkedIn")).isEqualTo(Boolean.FALSE);
        assertThat(later.field("code")).isEqualTo(first.field("code"));
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-005] ingresso inexistente ou id malformado: 404 ticket_not_found literal")
    void unknownTicket() {
        for (String id : new String[] { UUID.randomUUID().toString(), "abc" }) {
            Reply r = api.ticket(key, id);
            assertThat(r.status()).as(id).isEqualTo(404);
            assertThat(r.body()).isEqualTo(TICKET_NOT_FOUND);
        }
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-012] status literais do banco, em minúsculas, para os cinco estados")
    void literalStatuses() {
        UUID event = event(10);
        for (String status : new String[] { "pending", "confirmed", "declined", "cancelled", "refunded" }) {
            UUID ticket = f.fixtures().ticket(event, status);
            Reply r = api.ticket(key, ticket);
            assertThat(r.status()).isEqualTo(200);
            assertThat(r.field("status")).isEqualTo(status);
        }
    }

    // ------------------------------------------------------------------ autenticação

    @Test
    @DisplayName("[TS-F04-001][CT-F04-006] três rotas: sem chave, chave inválida e chave inativa = 401 literal; chave válida = 2xx")
    void authenticationOnAllRoutes() {
        UUID event = event(10);
        UUID ticket = buy(event, "0001").ticketId();
        String inactive = new PartnerFixtures(jdbc).partner(false).key();
        String body = "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card("0001") + "\"}";
        String purchasePath = "/api/partner/events/" + event + "/purchases";

        for (String bad : new String[] { null, "", "invalida-eval", inactive }) {
            for (Reply r : List.of(api.events(bad), api.post(purchasePath, bad, PartnerClient.JSON, body),
                    api.ticket(bad, ticket))) {
                assertThat(r.status()).isEqualTo(401);
                assertThat(r.body()).isEqualTo(UNAUTHORIZED);
            }
        }
        assertThat(f.tickets(event)).isEqualTo(1);

        assertThat(api.events(key).status()).isEqualTo(200);
        assertThat(api.post(purchasePath, key, PartnerClient.JSON, body).status()).isEqualTo(202);
        assertThat(api.ticket(key, ticket).status()).isEqualTo(200);
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-006] sessão web sem chave não abre a API; a chave não abre rotas web; nada é gravado")
    void webSessionAndApiKeyDoNotSubstituteEachOther() {
        Account participant = f.participant();
        Account organizer = f.organizer();
        UUID event = event(5);
        String body = "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card("0001") + "\"}";

        for (var r : List.of(participant.session().get("/api/partner/events"),
                organizer.session().get("/api/partner/events"),
                participant.session().post("/api/partner/events/" + event + "/purchases", body))) {
            assertThat(r.status()).isEqualTo(401);
            assertThat(r.body()).isEqualTo(UNAUTHORIZED);
        }
        // Chave em query string ou no corpo não substitui o cabeçalho.
        assertThat(api.get("/api/partner/events?X-Api-Key=" + key, null).status()).isEqualTo(401);
        assertThat(api.post("/api/partner/events/" + event + "/purchases", null, PartnerClient.JSON,
                "{\"apiKey\":\"" + key + "\",\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card("0001") + "\"}")
                .status()).isEqualTo(401);
        // A chave de parceiro não autentica rotas de pessoas.
        assertThat(api.get("/api/me/tickets", key).status()).isEqualTo(401);
        assertThat(api.get("/api/organizer/events", key).status()).isEqualTo(401);
        assertThat(f.tickets(event)).isZero();
    }

    @Test
    @DisplayName("[TS-F04-004][XAC-F03-F04] preço histórico entre canais: 10000 + 10000 + 15000 gravados; listagem mostra o preço atual")
    void historicalPriceAcrossChannels() {
        UUID organizerId = f.fixtures().user("organizer");
        UUID event = f.publishedEvent(organizerId, 5, 10_000);
        UUID web = UUID.fromString(f.purchase(f.participant(), event, "0001").field("ticketId"));
        UUID partnerTicket = buy(event, "0001").ticketId();
        // Troca de preço pela tabela, como a edição do organizador (F02) gravaria; só compras futuras usam.
        jdbc.update("update events set price_cents = 15000 where id = ?", event);
        UUID later = buy(event, "0001").ticketId();

        assertThat(api.events(key).event(event).get("priceCents")).isEqualTo(15000);
        Map<UUID, Long> prices = new LinkedHashMap<>();
        for (UUID t : List.of(web, partnerTicket, later)) {
            prices.put(t, jdbc.queryForObject("select price_cents from tickets where id = ?", Long.class, t));
        }
        assertThat(prices).containsEntry(web, 10_000L).containsEntry(partnerTicket, 10_000L)
                .containsEntry(later, 15_000L);
        assertThat(prices.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(35_000L);
    }

    // ------------------------------------------------------------------ erros da compra

    @Test
    @DisplayName("[TS-F04-001][CT-F04-007] corpo inválido: 422 invalid_request literal em todas as formas e nenhum ingresso")
    void invalidBodies() {
        UUID event = event(5);
        String path = "/api/partner/events/" + event + "/purchases";
        String card = card("0001");
        Map<String, String[]> cases = new LinkedHashMap<>();
        cases.put("sem buyerEmail", new String[] { PartnerClient.JSON, "{\"cardNumber\":\"" + card + "\"}" });
        cases.put("sem cardNumber", new String[] { PartnerClient.JSON, "{\"buyerEmail\":\"ana@example.com\"}" });
        cases.put("e-mail sem formato", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":\"ana\",\"cardNumber\":\"" + card + "\"}" });
        cases.put("cartão com 15 dígitos", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card.substring(1) + "\"}" });
        cases.put("cartão com 17 dígitos", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card + "1\"}" });
        cases.put("cartão com letra", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card.substring(1) + "A\"}" });
        cases.put("cartão numérico", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":" + card + "}" });
        cases.put("e-mail numérico", new String[] { PartnerClient.JSON,
                "{\"buyerEmail\":42,\"cardNumber\":\"" + card + "\"}" });
        cases.put("JSON malformado", new String[] { PartnerClient.JSON, "{" });
        cases.put("array", new String[] { PartnerClient.JSON, "[]" });
        cases.put("corpo vazio", new String[] { PartnerClient.JSON, "" });
        cases.put("sem corpo", new String[] { PartnerClient.JSON, null });
        cases.put("sem Content-Type", new String[] { null,
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card + "\"}" });
        cases.put("Content-Type texto", new String[] { "text/plain",
                "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card + "\"}" });

        cases.forEach((name, c) -> {
            Reply r = api.post(path, key, c[0], c[1]);
            assertThat(r.status()).as(name).isEqualTo(422);
            assertThat(r.body()).as(name).isEqualTo(INVALID_REQUEST);
        });
        assertThat(f.tickets(event)).isZero();
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-008] evento inexistente, id malformado, rascunho ou cancelado: 404 event_not_available")
    void eventNotAvailable() {
        UUID draft = event("draft", 5);
        UUID cancelled = event("cancelled", 5);
        for (Object id : new Object[] { UUID.randomUUID(), "abc", draft, cancelled }) {
            Reply r = api.purchase(key, id, "comprador@example.com", card("0001"));
            assertThat(r.status()).as(String.valueOf(id)).isEqualTo(404);
            assertThat(r.body()).isEqualTo(EVENT_NOT_AVAILABLE);
        }
        assertThat(f.tickets(draft)).isZero();
        assertThat(f.tickets(cancelled)).isZero();
    }

    @Test
    @DisplayName("[TS-F04-001][CT-F04-009] evento esgotado: 409 sold_out literal e nenhum ingresso a mais")
    void soldOut() {
        UUID event = soldOutEvent();

        Reply r = buy(event, "0001");

        assertThat(r.status()).isEqualTo(409);
        assertThat(r.body()).isEqualTo(SOLD_OUT);
        assertThat(f.tickets(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[TS-F04-002][CT-F04-010] precedência com condições simultâneas: 401 → 422 → 404 → 409")
    void precedence() {
        UUID soldOut = soldOutEvent();
        UUID missing = UUID.randomUUID();
        UUID fullDraft = event("draft", 1);
        f.fixtures().ticket(fullDraft, "confirmed");
        String invalidBody = "{\"buyerEmail\":\"ana\"}";
        String shortCard = "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card("0001").substring(1) + "\"}";
        String valid = "{\"buyerEmail\":\"ana@example.com\",\"cardNumber\":\"" + card("0001") + "\"}";

        assertCase("a", api.post(purchases(missing), null, PartnerClient.JSON, invalidBody), 401, UNAUTHORIZED);
        assertCase("b", api.post(purchases(soldOut), "invalida-eval", PartnerClient.JSON, valid), 401, UNAUTHORIZED);
        assertCase("c", api.post(purchases(missing), key, PartnerClient.JSON, invalidBody), 422, INVALID_REQUEST);
        assertCase("d", api.post(purchases(soldOut), key, PartnerClient.JSON, shortCard), 422, INVALID_REQUEST);
        assertCase("c2", api.post(purchases("abc"), key, PartnerClient.JSON, "{"), 422, INVALID_REQUEST);
        assertCase("e", api.post(purchases(fullDraft), key, PartnerClient.JSON, valid), 404, EVENT_NOT_AVAILABLE);
        assertCase("f", api.post(purchases(soldOut), key, PartnerClient.JSON, valid), 409, SOLD_OUT);
        assertThat(f.tickets(soldOut)).isEqualTo(1);
    }

    private static String purchases(Object event) {
        return "/api/partner/events/" + event + "/purchases";
    }

    private static void assertCase(String name, Reply r, int status, String body) {
        assertThat(r.status()).as("caso " + name).isEqualTo(status);
        assertThat(r.body()).as("caso " + name).isEqualTo(body);
    }

    // ------------------------------------------------------------------ cross-feature (F01, F03)

    @Test
    @DisplayName("[TS-F04-004][CT-F04-014] dois canais, mesma disponibilidade: 2 pela vitrine, API vê 1 vaga, 3ª aceita, 4ª sold_out")
    void sameAvailabilityAcrossChannels() {
        UUID event = event(3);
        assertThat(f.purchase(f.participant(), event, "0001").status()).isEqualTo(202);
        assertThat(f.purchase(f.participant(), event, "0001").status()).isEqualTo(202);

        assertThat(api.events(key).event(event).get("availableSeats")).isEqualTo(1);
        assertThat(buy(event, "0001").status()).isEqualTo(202);
        Reply fourth = buy(event, "0001");
        assertThat(fourth.status()).isEqualTo(409);
        assertThat(fourth.body()).isEqualTo(SOLD_OUT);

        // (b) esgotado pela API: a vitrine recusa com o mesmo código.
        UUID other = event(2);
        assertThat(buy(other, "0001").status()).isEqualTo(202);
        assertThat(buy(other, "0001").status()).isEqualTo(202);
        var storefront = f.purchase(f.participant(), other, "0001");
        assertThat(storefront.status()).isEqualTo(409);
        assertThat(storefront.field("error")).isEqualTo("sold_out");
    }

    @Test
    @DisplayName("[TS-F04-004][CT-F04-015] ingresso da vitrine consultável pela API com code, eventId e status iguais")
    void storefrontTicketVisibleToPartner() {
        Account buyer = f.participant();
        UUID event = event(5);
        UUID ticket = UUID.fromString(f.purchase(buyer, event, "0001").field("ticketId"));

        Reply viaApi = api.ticket(key, ticket);
        var viaMe = buyer.session().get("/api/me/tickets/" + ticket);

        assertThat(viaApi.status()).isEqualTo(200);
        assertThat(viaApi.field("code")).isEqualTo(viaMe.field("code"));
        assertThat(viaApi.field("eventId")).isEqualTo(viaMe.field("eventId"));
        assertThat(viaApi.field("status")).isEqualTo(viaMe.field("status"));
    }

    @Test
    @DisplayName("[TS-F04-004][CT-F04-016] mesma máquina de estados: aprovado confirma, recusado libera a vaga")
    void sameStateMachine() {
        UUID event = event(2);
        UUID approved = buy(event, "0001").ticketId();
        UUID declined = buy(event, "0002").ticketId();

        PurchaseFixtures.await(() -> "confirmed".equals(api.ticket(key, approved).field("status"))
                && "declined".equals(api.ticket(key, declined).field("status")), GATEWAY, "gateway processado");
        assertThat(api.events(key).event(event).get("availableSeats")).isEqualTo(1);
    }

    @Test
    @DisplayName("[TS-F04-004][CT-F04-017] mesma regra de cartão nos dois canais: 15 dígitos e letra = 422 e nenhum ingresso")
    void sameCardRule() {
        UUID event = event(5);
        for (String bad : new String[] { card("0001").substring(1), card("0001").substring(1) + "A" }) {
            Reply viaApi = api.purchase(key, event, "ana@example.com", bad);
            assertThat(viaApi.status()).isEqualTo(422);
            assertThat(viaApi.body()).isEqualTo(INVALID_REQUEST);
            var viaStorefront = f.participant().session().post("/api/me/events/" + event + "/purchases",
                    "{\"cardNumber\":\"" + bad + "\"}");
            assertThat(viaStorefront.status()).isEqualTo(422);
            assertThat(viaStorefront.field("error")).isEqualTo("invalid_request");
        }
        assertThat(f.tickets(event)).isZero();
    }

    @Test
    @DisplayName("[TS-F04-004][CT-F04-018] compra de parceiro com o e-mail de um participante não entra na conta dele")
    void partnerPurchaseIsNotLinkedToParticipant() {
        Account participant = f.participant();
        UUID event = event(5);

        Reply r = api.purchase(key, event, participant.email(), card("0001"));

        assertThat(r.status()).isEqualTo(202);
        assertThat(participant.session().get("/api/me/tickets").body()).doesNotContain(r.field("ticketId"));
        assertThat(api.ticket(key, r.ticketId()).status()).isEqualTo(200);
        assertThat(jdbc.queryForObject("select participant_id from tickets where id = ?", UUID.class, r.ticketId()))
                .isNull();
    }
}
