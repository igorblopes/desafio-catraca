package br.com.catraca.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.identity.domain.PartnerKeyHash;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.IntegrationTest;

/** Senha só como BCrypt, chave só como SHA-256, nenhuma das duas nos logs (TS-F01-007; CT-F01-008). */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class CredentialStorageIT {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @DisplayName("[TS-F01-007][CT-F01-008] hashes no banco e nada em claro nos logs")
    void credentialsAreHashedAndNeverLogged(CapturedOutput output) {
        String password = "Senha-Unica-" + UUID.randomUUID();
        String email = "hash-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String key = "chave-unica-" + UUID.randomUUID();
        jdbc.update("insert into partner_credentials (id, name, key_hash) values (?, ?, ?)",
                UUID.randomUUID(), "it-" + UUID.randomUUID(), PartnerKeyHash.of(key));

        BrowserSession browser = new BrowserSession(port);
        assertThat(browser.register("Hash", email, password).status()).isEqualTo(201);
        assertThat(browser.login(email, password).status()).isEqualTo(200);
        assertThat(new BrowserSession(port).login(email, "errada-" + password).status()).isEqualTo(401);
        // Desde a F04 a rota existe: a chave válida responde 200 (antes, 404 sem rota).
        assertThat(browser.get("/api/partner/events", "X-Api-Key", key).status()).isEqualTo(200);
        assertThat(browser.get("/api/partner/events", "X-Api-Key", key + "x").status()).isEqualTo(401);

        String hash = jdbc.queryForObject("select password_hash from users where email = ?", String.class, email);
        assertThat(hash).startsWith("{bcrypt}$2a$10$").doesNotContain(password);
        String keyHash = jdbc.queryForObject("select key_hash from partner_credentials where key_hash = ?",
                String.class, PartnerKeyHash.of(key));
        assertThat(keyHash).matches("[0-9a-f]{64}").isNotEqualTo(key);

        assertThat(output.getAll()).doesNotContain(password).doesNotContain(key).doesNotContain(email)
                .contains("auth.login_succeeded").contains("auth.login_failed");
    }
}
