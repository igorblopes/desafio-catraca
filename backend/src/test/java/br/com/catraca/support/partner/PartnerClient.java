package br.com.catraca.support.partner;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.boot.json.JsonParserFactory;

/**
 * Cliente HTTP de parceiro para os testes de contrato da F04 (TS-F04-001, 002): chamadas cruas
 * contra o servidor real ({@code RANDOM_PORT}), sem sessão nem CSRF, com controle total do
 * cabeçalho {@code X-Api-Key}, do {@code Content-Type} e do corpo, para que corpos malformados e
 * cabeçalhos ausentes cheguem ao servidor exatamente como um parceiro os mandaria.
 */
public final class PartnerClient {

    public static final String JSON = "application/json";

    private final String base;
    private final HttpClient http;

    public PartnerClient(int port) {
        this.base = "http://127.0.0.1:" + port;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    /** GET; {@code key} nulo = sem cabeçalho {@code X-Api-Key}. */
    public Reply get(String path, String key) {
        return send(HttpRequest.newBuilder(URI.create(base + path)).GET(), key, null);
    }

    /** POST com corpo cru; {@code contentType} ou {@code body} nulos = ausentes. */
    public Reply post(String path, String key, String contentType, String body) {
        HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        return send(HttpRequest.newBuilder(URI.create(base + path)).POST(publisher), key, contentType);
    }

    public Reply purchase(String key, Object eventId, String buyerEmail, String cardNumber) {
        return post("/api/partner/events/" + eventId + "/purchases", key, JSON,
                "{\"buyerEmail\":\"" + buyerEmail + "\",\"cardNumber\":\"" + cardNumber + "\"}");
    }

    public Reply ticket(String key, Object ticketId) {
        return get("/api/partner/tickets/" + ticketId, key);
    }

    public Reply events(String key) {
        return get("/api/partner/events", key);
    }

    private Reply send(HttpRequest.Builder builder, String key, String contentType) {
        if (key != null) {
            builder.header("X-Api-Key", key);
        }
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        try {
            HttpResponse<String> response = http.send(builder.timeout(Duration.ofSeconds(30)).build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Reply(response.statusCode(), response.body(),
                    response.headers().firstValue("Content-Type").orElse(null));
        } catch (IOException e) {
            throw new IllegalStateException("falha HTTP", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrompido", e);
        }
    }

    /** Status, corpo cru e {@code Content-Type} da resposta. */
    public record Reply(int status, String body, String contentType) {

        public Map<String, Object> object() {
            return JsonParserFactory.getJsonParser().parseMap(body);
        }

        public List<Object> array() {
            return JsonParserFactory.getJsonParser().parseList(body);
        }

        public String field(String name) {
            Object value = object().get(name);
            return value == null ? null : value.toString();
        }

        public UUID ticketId() {
            return UUID.fromString(field("ticketId"));
        }

        /** Item da listagem com o {@code id} pedido, ou nulo. */
        @SuppressWarnings("unchecked")
        public Map<String, Object> event(UUID id) {
            return array().stream().map(o -> (Map<String, Object>) o).filter(e -> id.toString().equals(e.get("id")))
                    .findFirst().orElse(null);
        }
    }
}
