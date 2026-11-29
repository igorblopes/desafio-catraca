package br.com.catraca.identity.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.identity.api.PartnerAuthenticator;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Seed das contas e da chave com dados reais no PostgreSQL (TS-F01-009; CT-F01-010 e CT-F01-011;
 * AC-ENG-005 e AC-ENG-006). Roda a contribuição numa transação própria, como o {@code SeedRunner}
 * na subida e no {@code scripts/seed.sh} (o comando completo é coberto pelo SeedCommandIT e pelo GATE-11).
 */
@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class IdentitySeedIT {

    private static final String COUNTS = """
            select (select count(*) from users) as users,
                   (select count(*) from users where role = 'organizer') as organizers,
                   (select count(*) from partner_credentials) as partners""";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private IdentitySeedContributor contributor;

    @Autowired
    private PartnerAuthenticator partners;

    @Value("${catraca.seed.password}")
    private String seedPassword;

    @Value("${catraca.seed.partner-key}")
    private String seedKey;

    private void runSeed() {
        // Mesma execução do SeedRunner: uma transação própria por contribuição.
        transactions.executeWithoutResult(status -> contributor.seed());
    }

    private Map<String, Object> seedIds() {
        return Map.of(
                "a", id("organizador.a@catraca.test"),
                "b", id("organizador.b@catraca.test"),
                "p", id("participante@catraca.test"));
    }

    private UUID id(String email) {
        return jdbc.queryForObject("select id from users where email = ?", UUID.class, email);
    }

    @Test
    @DisplayName("[TS-F01-009][CT-F01-010][CT-F01-011] seed 2×: contas únicas, ids e dados preservados, logins ok")
    void seedIsIdempotentAndUsable(CapturedOutput output) {
        runSeed();
        Map<String, Object> idsBefore = seedIds();
        assertThat(idsBefore.values()).doesNotHaveDuplicates();

        // Participante criado pelo uso entre as execuções: a seed não pode apagá-lo nem alterá-lo.
        BrowserSession extra = new BrowserSession(port);
        String extraEmail = "extra-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String extraId = extra.register("Extra", extraEmail, "senha-extra-123").field("id");

        Map<String, Object> countsBefore = jdbc.queryForMap(COUNTS);
        runSeed();
        runSeed();
        Map<String, Object> countsAfter = jdbc.queryForMap(COUNTS);

        assertThat(countsAfter).isEqualTo(countsBefore);
        assertThat(seedIds()).isEqualTo(idsBefore);
        assertThat(jdbc.queryForObject("select count(*) from users where email in "
                + "('organizador.a@catraca.test','organizador.b@catraca.test','participante@catraca.test')",
                Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select role from users where email = 'organizador.a@catraca.test'",
                String.class)).isEqualTo("organizer");
        assertThat(jdbc.queryForObject("select role from users where email = 'organizador.b@catraca.test'",
                String.class)).isEqualTo("organizer");
        assertThat(jdbc.queryForObject("select role from users where email = 'participante@catraca.test'",
                String.class)).isEqualTo("participant");
        assertThat(jdbc.queryForObject("select count(*) from partner_credentials where name = 'Parceiro Demo' and active",
                Integer.class)).isEqualTo(1);
        assertThat(id(extraEmail).toString()).isEqualTo(extraId);

        // As três contas entram com a senha da seed; a chave autentica o parceiro.
        assertThat(login("organizador.a@catraca.test")).isEqualTo("organizer");
        assertThat(login("organizador.b@catraca.test")).isEqualTo("organizer");
        assertThat(login("participante@catraca.test")).isEqualTo("participant");
        assertThat(partners.authenticate(seedKey)).isPresent();

        assertThat(output.getAll()).contains("catraca.seed contributor=identity")
                .doesNotContain("divergence=")
                .doesNotContain(seedPassword)
                .doesNotContain(seedKey);
    }

    private String login(String email) {
        BrowserSession session = new BrowserSession(port);
        assertThat(session.login(email, seedPassword).status()).isEqualTo(200);
        return session.get("/api/auth/me").field("role");
    }
}
