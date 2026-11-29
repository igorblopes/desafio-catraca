package br.com.catraca.events;

import static org.assertj.core.api.Assertions.assertThat;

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
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Gestão de eventos e vitrine pela API real, com sessões reais da F01 e PostgreSQL real
 * (TS-F02-001..005; CP-F02-02..04). Ocupação só por fixture SQL de ingressos: a prova com
 * compras reais é do contrato da F03 (VAL-001, CT-F03-021/022). Resultados são validações do
 * implementador, não avaliação independente.
 */
@IntegrationTest
class EventManagementIT {

    private static final String PASSWORD = "senha-de-teste-1";
    private static final String BASE = "/api/organizer/events";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwords;

    private Fixtures fixtures;
    private BrowserSession orgA;
    private UUID orgAId;
    private BrowserSession orgB;

    @BeforeEach
    void sessions() {
        fixtures = new Fixtures(jdbc);
        orgAId = user("organizer");
        orgA = login(orgAId);
        orgB = login(user("organizer"));
    }

    private UUID user(String role) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, 'Evento IT', ?)", id,
                id + "@events.test", passwords.encode(PASSWORD), role);
        return id;
    }

    private BrowserSession login(UUID userId) {
        BrowserSession session = new BrowserSession(port);
        assertThat(session.login(userId + "@events.test", PASSWORD).status()).isEqualTo(200);
        return session;
    }

    private static String future(int days) {
        return Instant.now().plus(days, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static String past(long minutes) {
        return Instant.now().minus(minutes, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static String body(String name, String startsAt, String venue, Object capacity, Object priceCents) {
        return "{\"name\":" + quote(name) + ",\"startsAt\":" + quote(startsAt) + ",\"venue\":" + quote(venue)
                + ",\"capacity\":" + capacity + ",\"priceCents\":" + priceCents + "}";
    }

    private static String quote(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    private Response put(BrowserSession session, UUID id, String json) {
        return session.put(BASE + "/" + id, json);
    }

    private UUID create(BrowserSession session, String name, int capacity, long priceCents) {
        Response created = session.post(BASE, body(name, future(30), "Sala 1", capacity, priceCents));
        assertThat(created.status()).as(created.body()).isEqualTo(201);
        return UUID.fromString(created.field("id"));
    }

    private UUID published(BrowserSession session, String name, int capacity) {
        UUID id = create(session, name, capacity, 10_000);
        assertThat(session.post(BASE + "/" + id + "/publish", null).status()).isEqualTo(200);
        return id;
    }

    private Map<String, Object> row(UUID id) {
        return jdbc.queryForMap("""
                select organizer_id, name, venue, starts_at, capacity, price_cents, status, published_at, updated_at
                  from events where id = ?""", id);
    }

    private int eventCount() {
        return jdbc.queryForObject("select count(*) from events", Integer.class);
    }

    private static List<Object> list(Response response) {
        return JsonParserFactory.getJsonParser().parseList(response.body());
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> find(Response listResponse, UUID id) {
        return list(listResponse).stream().map(o -> (Map<String, Object>) o)
                .filter(e -> id.toString().equals(e.get("id"))).findFirst().orElse(null);
    }

    @Test
    @DisplayName("[CT-F02-001][TS-F02-002] criação válida nasce rascunho com dono = ator; id, dono e status do corpo são ignorados")
    void createdAsDraftOwnedByActor() {
        String startsAt = future(30);
        UUID otherOrganizer = user("organizer");
        Response created = orgA.post(BASE, "{\"name\":\"EVAL-F02-001\",\"startsAt\":\"" + startsAt
                + "\",\"venue\":\"Sala 1\",\"capacity\":5,\"priceCents\":10000,\"status\":\"published\",\"organizerId\":\""
                + otherOrganizer + "\",\"id\":\"" + UUID.randomUUID() + "\",\"publishedAt\":\"" + startsAt + "\"}");

        assertThat(created.status()).isEqualTo(201);
        Map<String, Object> json = created.json();
        assertThat(json).containsEntry("name", "EVAL-F02-001").containsEntry("startsAt", startsAt)
                .containsEntry("venue", "Sala 1").containsEntry("capacity", 5).containsEntry("priceCents", 10000)
                .containsEntry("status", "draft").containsEntry("organizerId", orgAId.toString());
        assertThat(json.keySet()).containsExactlyInAnyOrder("id", "organizerId", "name", "startsAt", "venue",
                "capacity", "priceCents", "status");
        Map<String, Object> row = row(UUID.fromString(created.field("id")));
        assertThat(row.get("organizer_id")).isEqualTo(orgAId);
        assertThat(row.get("status")).isEqualTo("draft");
        assertThat(row.get("published_at")).isNull();
        assertThat(row.get("price_cents")).isEqualTo(10_000L);
    }

    @Test
    @DisplayName("[CT-F02-002][TS-F02-001] dados inválidos: 422 invalid_request e nada criado ou alterado")
    void invalidDataRejected() {
        UUID existing = create(orgA, "Base", 5, 10_000);
        Map<String, Object> before = row(existing);
        int count = eventCount();
        String date = future(30);
        List<String> variations = List.of(
                body("X", date, "Sala", 0, 100), body("X", date, "Sala", -1, 100),
                body("X", date, "Sala", "2.5", 100), body("X", date, "Sala", "\"5\"", 100),
                body("X", date, "Sala", 5, 0), body("X", date, "Sala", 5, -100), body("X", date, "Sala", 5, "10.5"),
                body(null, date, "Sala", 5, 100), body("X", date, null, 5, 100), body("X", null, "Sala", 5, 100),
                body("X", "amanhã", "Sala", 5, 100), "{\"startsAt\":\"" + date + "\",\"venue\":\"S\",\"capacity\":5,"
                        + "\"priceCents\":100}",
                "{nao-e-json", "[]");
        for (String variation : variations) {
            Response response = orgA.post(BASE, variation);
            assertThat(response.status()).as(variation).isEqualTo(422);
            assertThat(response.field("error")).as(variation).isEqualTo("invalid_request");
        }
        assertThat(put(orgA, existing, body("Base", date, "Sala 1", 0, 10_000)).status()).isEqualTo(422);
        assertThat(put(orgA, existing, body("Base", date, "Sala 1", 5, 0)).status()).isEqualTo(422);
        assertThat(put(orgA, existing, body("Novo nome", date, "Sala 1", 0, 0)).field("error"))
                .isEqualTo("invalid_request");
        assertThat(eventCount()).isEqualTo(count);
        assertThat(row(existing)).isEqualTo(before);
    }

    @Test
    @DisplayName("[CT-F02-002] 422 informa os campos inválidos")
    void validationListsFields() {
        Response response = orgA.post(BASE, body(null, past(60), "", "2.5", 0));
        assertThat(response.status()).isEqualTo(422);
        assertThat(response.json().get("fields"))
                .isEqualTo(List.of("name", "startsAt", "venue", "capacity", "priceCents"));
    }

    @Test
    @DisplayName("[CT-F02-003][R01] data passada (ontem e 1 minuto atrás) rejeitada na criação")
    void pastDateRejectedOnCreate() {
        int count = eventCount();
        assertThat(orgA.post(BASE, body("Passado", past(24 * 60), "Sala", 5, 100)).status()).isEqualTo(422);
        assertThat(orgA.post(BASE, body("Passado", past(1), "Sala", 5, 100)).status()).isEqualTo(422);
        assertThat(eventCount()).isEqualTo(count);
    }

    @Test
    @DisplayName("[CT-F02-004][R01] data passada rejeitada na edição de rascunho e de publicado; data futura aceita")
    void pastDateRejectedOnEdit() {
        UUID draft = create(orgA, "Rascunho", 5, 100);
        UUID published = published(orgA, "Publicado", 5);
        for (UUID id : List.of(draft, published)) {
            Map<String, Object> before = row(id);
            assertThat(put(orgA, id, body("Editado", past(24 * 60), "Sala", 5, 100)).status()).isEqualTo(422);
            assertThat(row(id)).isEqualTo(before);
        }
        String newDate = future(60);
        Response ok = put(orgA, published, body("Publicado", newDate, "Sala", 5, 100));
        assertThat(ok.status()).isEqualTo(200);
        assertThat(ok.field("startsAt")).isEqualTo(newDate);
        assertThat(ok.field("status")).isEqualTo("published");
    }

    @Test
    @DisplayName("[CT-F02-005][TS-F02-003] rascunho fora da vitrine; detalhe 404 para rascunho, inexistente e id malformado")
    void draftNotPublic() {
        BrowserSession anon = new BrowserSession(port);
        UUID draft = create(orgA, "Rascunho invisível", 5, 100);

        assertThat(find(anon.get("/api/public/events"), draft)).isNull();
        for (String path : List.of(draft.toString(), UUID.randomUUID().toString(), "abc", "1-1-1-1-1")) {
            Response detail = anon.get("/api/public/events/" + path);
            assertThat(detail.status()).as(path).isEqualTo(404);
            assertThat(detail.field("error")).isEqualTo("not_found");
            assertThat(detail.body()).doesNotContain("Rascunho invisível");
        }
    }

    @Test
    @DisplayName("[CT-F02-006][TS-F02-003] publicação: aparece na vitrine com as vagas; publicar de novo = 409 invalid_transition")
    void publication() {
        BrowserSession anon = new BrowserSession(port);
        UUID id = create(orgA, "Publicável", 5, 10_000);

        Response published = orgA.post(BASE + "/" + id + "/publish", null);
        assertThat(published.status()).isEqualTo(200);
        assertThat(published.field("status")).isEqualTo("published");
        assertThat(row(id).get("published_at")).isNotNull();

        Map<String, Object> listed = find(anon.get("/api/public/events"), id);
        assertThat(listed).isNotNull();
        assertThat(listed).containsEntry("availableSeats", 5).containsEntry("priceCents", 10000)
                .containsEntry("name", "Publicável");
        assertThat(listed.keySet()).containsExactlyInAnyOrder("id", "name", "startsAt", "venue", "priceCents",
                "availableSeats");
        Response detail = anon.get("/api/public/events/" + id);
        assertThat(detail.status()).isEqualTo(200);
        assertThat(detail.json()).isEqualTo(listed);

        Response again = orgA.post(BASE + "/" + id + "/publish", null);
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.field("error")).isEqualTo("invalid_transition");
        assertThat(row(id).get("status")).isEqualTo("published");
    }

    @Test
    @DisplayName("[CT-F02-007][TS-F02-003] esgotado por fixture continua na vitrine com 0 vagas; declined não ocupa")
    void soldOutStaysListed() {
        BrowserSession anon = new BrowserSession(port);
        UUID id = published(orgA, "Esgotado", 2);
        fixtures.ticket(id, "pending");
        fixtures.ticket(id, "confirmed");
        fixtures.ticket(id, "declined");

        assertThat(find(anon.get("/api/public/events"), id)).containsEntry("availableSeats", 0);
        assertThat(anon.get("/api/public/events/" + id).json()).containsEntry("availableSeats", 0);
    }

    @Test
    @DisplayName("[R05] vagas = lotação - (pending + confirmed); cancelled e refunded não ocupam")
    void availabilityCountsOnlyPendingAndConfirmed() {
        BrowserSession anon = new BrowserSession(port);
        UUID id = published(orgA, "Disponibilidade", 10);
        fixtures.ticket(id, "pending");
        fixtures.ticket(id, "confirmed");
        fixtures.ticket(id, "confirmed");
        fixtures.ticket(id, "declined");
        fixtures.ticket(id, "refunded");
        fixtures.ticket(id, "cancelled");
        assertThat(anon.get("/api/public/events/" + id).json()).containsEntry("availableSeats", 7);
    }

    @Test
    @DisplayName("[CT-F02-009] edição de publicado: novos dados persistidos e refletidos na vitrine (preço vigente)")
    void editPublished() {
        BrowserSession anon = new BrowserSession(port);
        UUID id = published(orgA, "Antes", 5);
        String newDate = future(45);

        Response edited = put(orgA, id, body("Depois", newDate, "Teatro", 6, 15_000));
        assertThat(edited.status()).isEqualTo(200);
        assertThat(edited.json()).containsEntry("name", "Depois").containsEntry("venue", "Teatro")
                .containsEntry("startsAt", newDate).containsEntry("capacity", 6).containsEntry("priceCents", 15000)
                .containsEntry("status", "published");
        Map<String, Object> row = row(id);
        assertThat(row.get("price_cents")).isEqualTo(15_000L);
        assertThat(row.get("organizer_id")).isEqualTo(orgAId);
        assertThat(anon.get("/api/public/events/" + id).json()).containsEntry("priceCents", 15000)
                .containsEntry("name", "Depois").containsEntry("availableSeats", 6);
        assertThat(orgA.get(BASE + "/" + id).json()).isEqualTo(edited.json());
    }

    @Test
    @DisplayName("[CT-F02-010][TS-F02-004][XAC-FND-F02-001] lotação 5 com 3 ocupadas (fixture): 8 e 3 aceitos, 2 = 409")
    void capacityAgainstOccupancy() {
        UUID id = published(orgA, "Lotação", 5);
        fixtures.ticket(id, "pending");
        fixtures.ticket(id, "pending");
        fixtures.ticket(id, "confirmed");
        fixtures.ticket(id, "declined");
        fixtures.ticket(id, "declined");
        String date = future(30);

        assertThat(put(orgA, id, body("Lotação", date, "Sala", 8, 10_000)).status()).isEqualTo(200);
        assertThat(row(id).get("capacity")).isEqualTo(8);
        assertThat(put(orgA, id, body("Lotação", date, "Sala", 3, 10_000)).status()).isEqualTo(200);
        assertThat(row(id).get("capacity")).isEqualTo(3);
        Map<String, Object> before = row(id);
        Response below = put(orgA, id, body("Outro nome", date, "Sala", 2, 20_000));
        assertThat(below.status()).isEqualTo(409);
        assertThat(below.field("error")).isEqualTo("capacity_below_occupied");
        // Recusa inteira: nem nome nem preço mudam junto (sem alteração parcial).
        assertThat(row(id)).isEqualTo(before);
        assertThat(row(id).get("capacity")).isEqualTo(3);
    }

    @Test
    @DisplayName("[CT-F02-011][XAC-F01-F02-001] cada organizador lista só os próprios eventos, em todos os status")
    void listingIsolation() {
        UUID aDraft = create(orgA, "A rascunho", 5, 100);
        UUID aPublished = published(orgA, "A publicado", 5);
        UUID bDraft = create(orgB, "B rascunho", 5, 100);
        UUID bPublished = published(orgB, "B publicado", 5);

        List<String> aIds = list(orgA.get(BASE)).stream().map(o -> ((Map<?, ?>) o).get("id").toString()).toList();
        List<String> bIds = list(orgB.get(BASE)).stream().map(o -> ((Map<?, ?>) o).get("id").toString()).toList();

        assertThat(aIds).containsExactlyInAnyOrder(aDraft.toString(), aPublished.toString());
        assertThat(bIds).containsExactlyInAnyOrder(bDraft.toString(), bPublished.toString());
    }

    @Test
    @DisplayName("[CT-F02-012][XAC-F01-F02-002] organizador B recebe 404 em todas as rotas de eventos de A; nada muda")
    void otherOrganizerGetsNotFound() {
        UUID aDraft = create(orgA, "Segredo de A", 5, 100);
        UUID aPublished = published(orgA, "Publicado de A", 5);

        for (UUID id : List.of(aDraft, aPublished)) {
            Map<String, Object> before = row(id);
            Response get = orgB.get(BASE + "/" + id);
            Response put = put(orgB, id, body("Tomado por B", future(10), "B", 50, 1));
            Response publish = orgB.post(BASE + "/" + id + "/publish", null);
            for (Response r : List.of(get, put, publish)) {
                assertThat(r.status()).isEqualTo(404);
                assertThat(r.field("error")).isEqualTo("not_found");
                assertThat(r.body()).doesNotContain("Segredo de A").doesNotContain("Publicado de A")
                        .doesNotContain(orgAId.toString());
            }
            assertThat(row(id)).isEqualTo(before);
        }
        // Corpo inválido também não revela nada: a posse é conferida antes da validação.
        assertThat(put(orgB, aDraft, "{}").status()).isEqualTo(404);
    }

    @Test
    @DisplayName("[CT-F02-013][XAC-F01-F02-003] visitante 401 e participante 403 em todas as rotas do organizador; nada muda")
    void visitorAndParticipantBlocked() {
        UUID id = create(orgA, "De A", 5, 100);
        Map<String, Object> before = row(id);
        int count = eventCount();
        BrowserSession anon = new BrowserSession(port);
        BrowserSession participant = login(user("participant"));
        String valid = body("Invasão", future(10), "X", 5, 100);

        for (var entry : Map.of(anon, 401, participant, 403).entrySet()) {
            BrowserSession s = entry.getKey();
            int expected = entry.getValue();
            assertThat(s.get(BASE).status()).isEqualTo(expected);
            assertThat(s.post(BASE, valid).status()).isEqualTo(expected);
            assertThat(s.get(BASE + "/" + id).status()).isEqualTo(expected);
            assertThat(put(s, id, valid).status()).isEqualTo(expected);
            assertThat(s.post(BASE + "/" + id + "/publish", null).status()).isEqualTo(expected);
        }
        assertThat(eventCount()).isEqualTo(count);
        assertThat(row(id)).isEqualTo(before);
    }

    @Test
    @DisplayName("[INV-006][R11] evento cancelado (fixture): edição e publicação = 409 event_cancelled; fora da vitrine")
    void cancelledEventIsFrozen() {
        BrowserSession anon = new BrowserSession(port);
        UUID id = fixtures.event(orgAId, "cancelled", 5, 100);
        Map<String, Object> before = row(id);

        Response put = put(orgA, id, body("Reviver", future(10), "X", 5, 100));
        assertThat(put.status()).isEqualTo(409);
        assertThat(put.field("error")).isEqualTo("event_cancelled");
        Response publish = orgA.post(BASE + "/" + id + "/publish", null);
        assertThat(publish.status()).isEqualTo(409);
        assertThat(publish.field("error")).isEqualTo("event_cancelled");
        assertThat(row(id)).isEqualTo(before);
        assertThat(orgA.get(BASE + "/" + id).field("status")).isEqualTo("cancelled");
        assertThat(find(anon.get("/api/public/events"), id)).isNull();
        assertThat(anon.get("/api/public/events/" + id).status()).isEqualTo(404);
    }

    @Test
    @DisplayName("[B-F02-06] vitrine ordenada por data, só publicados, sem dados privados")
    void storefrontOrderAndProjection() {
        BrowserSession anon = new BrowserSession(port);
        UUID later = create(orgA, "Depois", 5, 100);
        put(orgA, later, body("Depois", future(90), "Sala", 5, 100));
        orgA.post(BASE + "/" + later + "/publish", null);
        UUID sooner = create(orgB, "Antes", 5, 100);
        put(orgB, sooner, body("Antes", future(2), "Sala", 5, 100));
        orgB.post(BASE + "/" + sooner + "/publish", null);

        List<String> ids = list(anon.get("/api/public/events")).stream()
                .map(o -> ((Map<?, ?>) o).get("id").toString()).toList();
        assertThat(ids).containsSubsequence(sooner.toString(), later.toString());
        assertThat(anon.get("/api/public/events").body()).doesNotContain("organizerId").doesNotContain("capacity")
                .doesNotContain("\"status\"");
    }
}
