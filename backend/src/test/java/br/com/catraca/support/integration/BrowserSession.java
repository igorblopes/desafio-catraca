package br.com.catraca.support.integration;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.boot.json.JsonParserFactory;

/**
 * Cliente HTTP que se comporta como o navegador da SPA (PROC-SESSION): guarda cookies, obtém o
 * token CSRF do cookie {@code XSRF-TOKEN} e o devolve em {@code X-XSRF-TOKEN} nos POST. Fala com
 * a aplicação real (servidor em porta aleatória do {@link IntegrationTest}), então sessão,
 * cookies e filtros do Spring Security são os de verdade.
 */
public final class BrowserSession {

    private final String base;
    private final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    private final HttpClient client;

    public BrowserSession(int port) {
        this.base = "http://127.0.0.1:" + port;
        this.client = HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(Duration.ofSeconds(5)).build();
    }

    /** GET com cabeçalhos extras em pares nome, valor. */
    public Response get(String path, String... headers) {
        return send(HttpRequest.newBuilder(URI.create(base + path)).GET(), headers);
    }

    /** POST JSON com o token CSRF, como faz o cliente HTTP do frontend. */
    public Response post(String path, String json, String... headers) {
        String token = csrfToken();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", token)
                .POST(json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        return send(builder, headers);
    }

    /** PUT JSON com o token CSRF (F02: edição de evento). */
    public Response put(String path, String json, String... headers) {
        String token = csrfToken();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base + path))
                .header("Content-Type", "application/json")
                .header("X-XSRF-TOKEN", token)
                .PUT(HttpRequest.BodyPublishers.ofString(json));
        return send(builder, headers);
    }

    public Response login(String email, String password) {
        return post("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    public Response register(String name, String email, String password) {
        return post("/api/auth/register",
                "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    public Optional<String> cookie(String name) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equals(name))
                .map(HttpCookie::getValue)
                .findFirst();
    }

    /** Valor do cookie de sessão atual (vazio sem sessão). */
    public Optional<String> sessionId() {
        return cookie("JSESSIONID");
    }

    /** Coloca um cookie de sessão copiado de outro cliente (ex.: replay depois do logout). */
    public void useSessionId(String value) {
        HttpCookie cookie = new HttpCookie("JSESSIONID", value);
        cookie.setPath("/");
        cookie.setVersion(0);
        cookies.getCookieStore().add(URI.create(base), cookie);
    }

    private String csrfToken() {
        Optional<String> token = cookie("XSRF-TOKEN");
        if (token.isEmpty()) {
            // Qualquer leitura em /api/** emite o cookie (csrf.spa() da FND).
            get("/api/public/csrf");
            token = cookie("XSRF-TOKEN");
        }
        return token.orElseThrow(() -> new IllegalStateException("cookie XSRF-TOKEN não emitido"));
    }

    private Response send(HttpRequest.Builder builder, String... headers) {
        for (int i = 0; i + 1 < headers.length; i += 2) {
            builder.header(headers[i], headers[i + 1]);
        }
        try {
            HttpResponse<String> response = client.send(builder.timeout(Duration.ofSeconds(20)).build(),
                    HttpResponse.BodyHandlers.ofString());
            return new Response(response.statusCode(), response.body());
        } catch (IOException e) {
            throw new IllegalStateException("falha HTTP", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrompido", e);
        }
    }

    /** Status e corpo de uma resposta. */
    public record Response(int status, String body) {

        public Map<String, Object> json() {
            return JsonParserFactory.getJsonParser().parseMap(body);
        }

        public String field(String name) {
            Object value = json().get(name);
            return value == null ? null : value.toString();
        }
    }
}
