package br.com.catraca.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.identity.api.Partner;
import br.com.catraca.identity.api.PartnerAuthenticator;
import br.com.catraca.identity.domain.PartnerKeyHash;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;

/** Chave de parceiro: válida, ausente, inválida e inativa (TS-F01-006; CT-F01-007). */
@IntegrationTest
class PartnerKeyIT {

    private static final String UNAUTHORIZED = "{\"error\":\"unauthorized\"}";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PartnerAuthenticator partners;

    private UUID partner(String rawKey, boolean active) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into partner_credentials (id, name, key_hash, active) values (?, ?, ?, ?)",
                id, "it-" + id, PartnerKeyHash.of(rawKey), active);
        return id;
    }

    @Test
    @DisplayName("[TS-F01-006][CT-F01-007] sem, inválida e inativa = 401 literal; válida passa do filtro")
    void partnerKeyFilter() {
        String valid = "chave-valida-" + UUID.randomUUID();
        String inactive = "chave-inativa-" + UUID.randomUUID();
        partner(valid, true);
        partner(inactive, false);
        BrowserSession client = new BrowserSession(port);

        for (Response denied : new Response[] {
                client.get("/api/partner/events"),
                client.get("/api/partner/events", "X-Api-Key", "invalida"),
                client.get("/api/partner/events", "X-Api-Key", inactive),
                client.get("/api/partner/events", "X-Api-Key", PartnerKeyHash.of(valid)) }) {
            assertThat(denied.status()).isEqualTo(401);
            assertThat(denied.body()).isEqualTo(UNAUTHORIZED);
        }

        Response accepted = client.get("/api/partner/events", "X-Api-Key", valid);
        // Desde a F04 a rota existe: a chave válida chega ao controlador (antes, 404 sem rota).
        assertThat(accepted.status()).isEqualTo(200);
        assertThat(accepted.body()).doesNotContain("unauthorized");
    }

    @Test
    @DisplayName("[CAP-F01-003] PartnerAuthenticator devolve o parceiro ativo e vazio nos demais casos")
    void authenticatorContract() {
        String valid = "chave-" + UUID.randomUUID();
        UUID id = partner(valid, true);
        String inactive = "chave-" + UUID.randomUUID();
        partner(inactive, false);

        assertThat(partners.authenticate(valid)).contains(new Partner(id));
        assertThat(partners.authenticate(inactive)).isEmpty();
        assertThat(partners.authenticate("desconhecida")).isEmpty();
        assertThat(partners.authenticate("")).isEmpty();
        assertThat(partners.authenticate(null)).isEmpty();
        assertThat(partners.authenticate("x".repeat(10_000))).isEmpty();
    }
}
