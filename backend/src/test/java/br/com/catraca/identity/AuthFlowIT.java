package br.com.catraca.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Cadastro, login, logout e ator da sessão pela aplicação real (HTTP, Spring Security, sessão do
 * Tomcat e PostgreSQL). Cobre TS-F01-001..004 e TS-F01-008 (CT-F01-001..005 e CT-F01-009).
 */
@IntegrationTest
class AuthFlowIT {

    private static final String PASSWORD = "senha-de-teste-1";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwords;

    private BrowserSession browser() {
        return new BrowserSession(port);
    }

    private static String email(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private UUID organizer(String email) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, 'Org IT', 'organizer')",
                id, email, passwords.encode(PASSWORD));
        return id;
    }

    @Test
    @DisplayName("[TS-F01-001][CT-F01-001] cadastro cria participante, abre sessão e permite login em outra sessão")
    void registerOpensSessionAndAllowsLogin() {
        BrowserSession anon = browser();
        String email = email("p2");
        Response created = anon.register("P2", email, PASSWORD);

        assertThat(created.status()).isEqualTo(201);
        assertThat(created.json()).containsOnlyKeys("id", "name", "email", "role");
        assertThat(created.field("role")).isEqualTo("participant");
        assertThat(created.field("email")).isEqualTo(email);

        Response me = anon.get("/api/auth/me");
        assertThat(me.status()).isEqualTo(200);
        assertThat(me.field("id")).isEqualTo(created.field("id"));

        BrowserSession other = browser();
        Response login = other.login(email, PASSWORD);
        assertThat(login.status()).isEqualTo(200);
        assertThat(login.field("id")).isEqualTo(created.field("id"));
        assertThat(jdbc.queryForObject("select role from users where id = ?::uuid", String.class, created.field("id")))
                .isEqualTo("participant");
    }

    @Test
    @DisplayName("[TS-F01-004][CT-F01-005] cadastro com role=organizer e id no corpo cria participante com id do servidor")
    void registerIgnoresRoleAndIdFromBody() {
        BrowserSession anon = browser();
        String email = email("intruso");
        UUID chosenId = UUID.randomUUID();
        Response created = anon.post("/api/auth/register", "{\"name\":\"X\",\"email\":\"" + email + "\",\"password\":\""
                + PASSWORD + "\",\"role\":\"organizer\",\"ROLE\":\"ORGANIZER\",\"id\":\"" + chosenId + "\"}");

        assertThat(created.status()).isEqualTo(201);
        assertThat(created.field("role")).isEqualTo("participant");
        assertThat(created.field("id")).isNotEqualTo(chosenId.toString());
        assertThat(anon.get("/api/auth/me").field("role")).isEqualTo("participant");
        assertThat(anon.get("/api/organizer/events").status()).isEqualTo(403);
        assertThat(jdbc.queryForObject("select role from users where email = ?", String.class, email))
                .isEqualTo("participant");
    }

    @Test
    @DisplayName("[TS-F01-004][CT-F01-005] não há rota de cadastro de organizador")
    void noOrganizerRegistrationRoute() {
        BrowserSession anon = browser();
        String body = "{\"name\":\"X\",\"email\":\"" + email("org") + "\",\"password\":\"" + PASSWORD + "\"}";
        assertThat(anon.post("/api/auth/register/organizer", body).status()).isGreaterThanOrEqualTo(400);
        assertThat(anon.post("/api/organizer/register", body).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("[B-F01-01] cadastro inválido = 422 invalid_request, sem criar linha")
    void registerValidation() {
        BrowserSession anon = browser();
        String email = email("inv");
        assertThat(anon.register("", email, PASSWORD).field("error")).isEqualTo("invalid_request");
        assertThat(anon.register("N", "sem-arroba", PASSWORD).status()).isEqualTo(422);
        assertThat(anon.register("N", email, "curta").status()).isEqualTo(422);
        assertThat(anon.register("N".repeat(101), email, PASSWORD).status()).isEqualTo(422);
        assertThat(anon.post("/api/auth/register", "{\"name\":\"N\"}").status()).isEqualTo(422);
        assertThat(anon.post("/api/auth/register", "{nao-e-json").status()).isEqualTo(422);
        assertThat(jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, email)).isZero();
        assertThat(anon.get("/api/auth/me").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("[B-F01-01] e-mail duplicado (inclusive com outra caixa) = 409 email_taken")
    void duplicateEmail() {
        String email = email("dup");
        assertThat(browser().register("A", email, PASSWORD).status()).isEqualTo(201);
        Response again = browser().register("B", email.toUpperCase(), PASSWORD);
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.field("error")).isEqualTo("email_taken");
        assertThat(again.body()).doesNotContainIgnoringCase("constraint").doesNotContainIgnoringCase("users_email");
    }

    @Test
    @DisplayName("[B-F01-01][T-15] 10 cadastros simultâneos com o mesmo e-mail: 1 criado, 9 recusados")
    void concurrentRegistrationSameEmail() throws Exception {
        String email = email("conc");
        var run = ConcurrentExecution.run(10, Duration.ofSeconds(60),
                i -> () -> browser().register("C" + i, email, PASSWORD).status());
        assertThat(run.errors()).isEmpty();
        assertThat(run.countBy(o -> o.value())).containsEntry(201, 1L).containsEntry(409, 9L);
        assertThat(jdbc.queryForObject("select count(*) from users where email = ?", Integer.class, email))
                .isEqualTo(1);
    }

    @Test
    @DisplayName("[CT-F01-002] login troca o ID de sessão e devolve o papel do banco")
    void loginRotatesSession() {
        String emailA = email("orga");
        String emailB = email("orgb");
        UUID orgA = organizer(emailA);
        UUID orgB = organizer(emailB);
        BrowserSession browser = browser();

        Response first = browser.login(emailA, PASSWORD);
        assertThat(first.status()).isEqualTo(200);
        assertThat(first.json()).containsOnlyKeys("id", "name", "email", "role");
        assertThat(first.field("role")).isEqualTo("organizer");
        assertThat(first.field("id")).isEqualTo(orgA.toString());
        String sessionA = browser.sessionId().orElseThrow();

        // Fixação: o login seguinte, feito com a sessão já existente, recebe outra sessão.
        Response second = browser.login(emailB, PASSWORD);
        assertThat(second.field("id")).isEqualTo(orgB.toString());
        String sessionB = browser.sessionId().orElseThrow();
        assertThat(sessionB).isNotEqualTo(sessionA);

        BrowserSession replay = browser();
        replay.useSessionId(sessionA);
        assertThat(replay.get("/api/auth/me").status()).isEqualTo(401);
        assertThat(browser.get("/api/auth/me").field("id")).isEqualTo(orgB.toString());
    }

    @Test
    @DisplayName("[TS-F01-002][CT-F01-003] senha errada e e-mail inexistente: 401 com a mesma mensagem e sem sessão")
    void invalidCredentials() {
        String email = email("inv-login");
        assertThat(browser().register("I", email, PASSWORD).status()).isEqualTo(201);

        BrowserSession wrongPassword = browser();
        Response a = wrongPassword.login(email, "senha-errada-123");
        BrowserSession unknownEmail = browser();
        Response b = unknownEmail.login(email("ninguem"), PASSWORD);

        assertThat(a.status()).isEqualTo(401);
        assertThat(b.status()).isEqualTo(401);
        assertThat(a.field("error")).isEqualTo("invalid_credentials");
        assertThat(a.body()).isEqualTo(b.body());
        assertThat(wrongPassword.get("/api/auth/me").status()).isEqualTo(401);
        assertThat(unknownEmail.get("/api/auth/me").status()).isEqualTo(401);
        assertThat(wrongPassword.sessionId()).isEmpty();
        assertThat(browser().post("/api/auth/login", "{}").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("[TS-F01-003][CT-F01-004] logout = 204; me = 401; o cookie antigo deixa de valer")
    void logoutInvalidatesSession() {
        String email = email("logout");
        BrowserSession browser = browser();
        assertThat(browser.register("L", email, PASSWORD).status()).isEqualTo(201);
        // Desde a F03 /api/me/tickets tem controlador: o participante recebe a própria lista.
        assertThat(browser.get("/api/me/tickets").status()).isEqualTo(200);
        String oldSession = browser.sessionId().orElseThrow();

        assertThat(browser.post("/api/auth/logout", null).status()).isEqualTo(204);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(401);
        assertThat(browser.get("/api/me/tickets").status()).isEqualTo(401);

        BrowserSession replay = browser();
        replay.useSessionId(oldSession);
        assertThat(replay.get("/api/auth/me").status()).isEqualTo(401);
        assertThat(replay.get("/api/me/tickets").status()).isEqualTo(401);

        // Novo login funciona normalmente depois do logout.
        assertThat(browser.login(email, PASSWORD).status()).isEqualTo(200);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(200);
    }

    @Test
    @DisplayName("[B-F01-03] logout sem sessão = 401")
    void logoutWithoutSession() {
        assertThat(browser().post("/api/auth/logout", null).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("[TS-F01-008][CT-F01-009] o ator vem da sessão: userId na query e X-User-Id são ignorados")
    void actorComesFromSession() {
        UUID orgA = organizer(email("alvo"));
        String email = email("part");
        BrowserSession participant = browser();
        String myId = participant.register("P", email, PASSWORD).field("id");

        Response byQuery = participant.get("/api/auth/me?userId=" + orgA);
        Response byHeader = participant.get("/api/auth/me", "X-User-Id", orgA.toString());

        assertThat(byQuery.field("id")).isEqualTo(myId);
        assertThat(byQuery.field("role")).isEqualTo("participant");
        assertThat(byHeader.field("id")).isEqualTo(myId);
        assertThat(participant.get("/api/organizer/events", "X-User-Id", orgA.toString()).status()).isEqualTo(403);
    }

    @Test
    @DisplayName("[CT-F01-008] respostas de identidade não têm senha nem hash")
    void responsesNeverExposeSecrets() {
        BrowserSession browser = browser();
        String email = email("sem-hash");
        Response created = browser.register("S", email, PASSWORD);
        Response login = browser.login(email, PASSWORD);
        Response me = browser.get("/api/auth/me");
        for (Response r : new Response[] { created, login, me }) {
            assertThat(r.body()).doesNotContain(PASSWORD).doesNotContainIgnoringCase("password")
                    .doesNotContain("$2a$").doesNotContain("bcrypt");
        }
    }
}
