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

import br.com.catraca.identity.domain.PartnerKeyHash;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Regressão de F-H21-01 (docs/validation/harness/evaluation-001.md): a cadeia de parceiros é "sem
 * sessão" (FND spec §19, ADR-008). Uma chamada autenticada pela chave que leva também o cookie de
 * sessão de uma pessoa não pode criar, trocar nem invalidar essa sessão. Antes da correção, a
 * proteção contra fixação de sessão do Spring Security trocava o id da sessão a cada chamada de
 * parceiro autenticada, e o id antigo passava a dar 401 (CT-F07-017 instável no GATE-13).
 */
@IntegrationTest
class PartnerChainSessionIT {

    private static final String PASSWORD = "senha-de-teste-1";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwords;

    private BrowserSession loggedOrganizer() {
        String email = "org-ph-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, 'Org IT', 'organizer')",
                UUID.randomUUID(), email, passwords.encode(PASSWORD));
        BrowserSession browser = new BrowserSession(port);
        assertThat(browser.login(email, PASSWORD).status()).isEqualTo(200);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(200);
        return browser;
    }

    private String partnerKey() {
        String key = "chave-ph-" + UUID.randomUUID();
        UUID id = UUID.randomUUID();
        jdbc.update("insert into partner_credentials (id, name, key_hash, active) values (?, ?, ?, true)",
                id, "it-" + id, PartnerKeyHash.of(key));
        return key;
    }

    @Test
    @DisplayName("[F-H21-01][SEC-FND] chamada de parceiro com chave válida e cookie de sessão não troca nem invalida a sessão")
    void partnerCallKeepsPersonSession() {
        BrowserSession browser = loggedOrganizer();
        String key = partnerKey();
        String sessionBefore = browser.sessionId().orElseThrow();

        Response partner = browser.get("/api/partner/events", "X-Api-Key", key);

        assertThat(partner.status()).isEqualTo(200);
        // O CookieManager adota qualquer Set-Cookie: JSESSIONID da resposta; o id tem de continuar o mesmo.
        assertThat(browser.sessionId()).contains(sessionBefore);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(200);

        // O id original (sem depender do cookie guardado) continua válido.
        BrowserSession replay = new BrowserSession(port);
        replay.useSessionId(sessionBefore);
        assertThat(replay.get("/api/auth/me").status()).isEqualTo(200);
    }

    @Test
    @DisplayName("[F-H21-01][SEC-FND] 30 chamadas de parceiro simultâneas com o cookie da pessoa mantêm a sessão (cenário do CT-F07-017)")
    void concurrentPartnerCallsKeepPersonSession() throws Exception {
        BrowserSession browser = loggedOrganizer();
        String key = partnerKey();
        String sessionBefore = browser.sessionId().orElseThrow();

        var run = ConcurrentExecution.run(30, Duration.ofSeconds(30),
                i -> () -> browser.get("/api/partner/events", "X-Api-Key", key).status());

        assertThat(run.errors()).isEmpty();
        assertThat(run.countBy(o -> o.value())).containsOnlyKeys(200);
        assertThat(browser.sessionId()).contains(sessionBefore);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(200);
    }

    @Test
    @DisplayName("[F-H21-01][SEC-FND] cookie de sessão sem chave não autentica a API de parceiros e não altera a sessão")
    void sessionCookieAloneDoesNotAuthenticatePartnerApi() {
        BrowserSession browser = loggedOrganizer();
        String sessionBefore = browser.sessionId().orElseThrow();

        Response partner = browser.get("/api/partner/events");

        assertThat(partner.status()).isEqualTo(401);
        assertThat(partner.body()).isEqualTo("{\"error\":\"unauthorized\"}");
        assertThat(browser.sessionId()).contains(sessionBefore);
        assertThat(browser.get("/api/auth/me").status()).isEqualTo(200);
    }
}
