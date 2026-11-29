package br.com.catraca.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Matriz de papéis por prefixo com sessões reais criadas pelo login (TS-F01-005; CT-F01-006;
 * XAC-FND-F01-001). As rotas sonda ainda não têm controlador: o papel é checado antes do
 * roteamento, então 401/403 aparecem mesmo sem controlador, e o papel certo recebe 404 (ou 200 onde
 * a F02 criou o controlador).
 * Isto NÃO comprova o isolamento entre donos (R13 completa): ver XAC-F01-F02-* e XAC-F01-F03-*.
 */
@IntegrationTest
class RoleMatrixIT {

    private static final String PASSWORD = "senha-de-teste-1";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PasswordEncoder passwords;

    private BrowserSession loggedIn(String role) {
        String email = role + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, 'Matriz', ?)",
                UUID.randomUUID(), email, passwords.encode(PASSWORD), role);
        BrowserSession session = new BrowserSession(port);
        assertThat(session.login(email, PASSWORD).status()).isEqualTo(200);
        return session;
    }

    @Test
    @DisplayName("[TS-F01-005][CT-F01-006] 3 papéis × 2 prefixos (GET e POST)")
    void roleMatrix() {
        BrowserSession anon = new BrowserSession(port);
        BrowserSession participant = loggedIn("participant");
        BrowserSession organizer = loggedIn("organizer");

        String org = "/api/organizer/events";
        String me = "/api/me/tickets";

        assertThat(anon.get(org).status()).isEqualTo(401);
        assertThat(anon.get(me).status()).isEqualTo(401);
        assertThat(anon.get(org).field("error")).isEqualTo("unauthorized");

        assertThat(participant.get(org).status()).isEqualTo(403);
        assertThat(participant.get(org).field("error")).isEqualTo("forbidden");
        // Desde a F03 /api/me/tickets tem controlador: o participante recebe a própria lista.
        assertThat(participant.get(me).status()).isEqualTo(200);

        // Desde a F02 /api/organizer/events tem controlador: o organizador recebe a própria lista.
        assertThat(organizer.get(org).status()).isEqualTo(200);
        assertThat(organizer.get(me).status()).isEqualTo(403);

        // Escritas: o papel também é conferido antes de qualquer controlador.
        assertThat(anon.post(org, "{}").status()).isEqualTo(401);
        assertThat(participant.post(org, "{}").status()).isEqualTo(403);
        assertThat(organizer.post(me, "{}").status()).isEqualTo(403);
        assertThat(participant.post("/api/organizer/events/" + UUID.randomUUID() + "/cancel", null).status())
                .isEqualTo(403);
    }

    @Test
    @DisplayName("[CT-F01-006] sessão de pessoa não abre a API de parceiros")
    void personSessionIsNotPartner() {
        BrowserSession organizer = loggedIn("organizer");
        var response = organizer.get("/api/partner/events");
        assertThat(response.status()).isEqualTo(401);
        assertThat(response.body()).isEqualTo("{\"error\":\"unauthorized\"}");
    }
}
