package br.com.catraca.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import br.com.catraca.support.integration.IntegrationTest;
import jakarta.servlet.http.Cookie;

/**
 * Regras por prefixo de rota, antes de existir qualquer controlador (TASK-FND-007). Ajustado na
 * F01 só onde a F01 criou controlador ({@code /api/auth/login}); a intenção de cada caso foi mantida.
 * Na F02 as sondas "papel certo, rota sem controlador = 404" saíram de {@code /api/organizer/events}
 * e {@code /api/public/events}, que passaram a ter controlador, para rotas sonda sem controlador.
 */
@IntegrationTest
@AutoConfigureMockMvc
class SecurityPrefixIT {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "[SEC-FND] visitante em {0} = 401")
    @ValueSource(strings = { "/api/organizer/events", "/api/me/tickets", "/api/auth/me" })
    void anonymousIsUnauthorized(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
    }

    @ParameterizedTest(name = "[SEC-FND] {1} em {0} = {2}")
    @CsvSource({
            "/api/organizer/events, PARTICIPANT, 403",
            "/api/organizer/sonda-sem-controlador, ORGANIZER, 404",
            "/api/me/tickets, ORGANIZER, 403",
            // Desde a F03 /api/me/tickets tem controlador; a sonda do prefixo usa uma rota sem controlador.
            "/api/me/sonda-sem-controlador, PARTICIPANT, 404",
    })
    void rolesByPrefix(String path, String role, int expected) throws Exception {
        mockMvc.perform(get(path).with(user("fixture").roles(role))).andExpect(status().is(expected));
    }

    @ParameterizedTest(name = "[SEC-FND] rota aberta {0} sem controlador = 404")
    @ValueSource(strings = { "/api/public/sonda-sem-controlador", "/api/inexistente" })
    void openPrefixes(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[SEC-FND] /api/auth/login é aberta a visitante (desde a F01 tem controlador só de POST: GET = 405)")
    void authLoginIsOpen() throws Exception {
        mockMvc.perform(get("/api/auth/login")).andExpect(status().isMethodNotAllowed());
    }

    @ParameterizedTest(name = "[SEC-FND] parceiro sem chave válida em {0} = 401 literal")
    @ValueSource(strings = { "/api/partner/events", "/api/partner/tickets/abc" })
    void partnerNeedsKey(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(content().string("{\"error\":\"unauthorized\"}"));
        mockMvc.perform(get(path).header("X-Api-Key", "chave-invalida")).andExpect(status().isUnauthorized())
                .andExpect(content().string("{\"error\":\"unauthorized\"}"));
        mockMvc.perform(get(path).with(user("pessoa").roles("ORGANIZER"))).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("[SEC-FND] parceiro: POST sem chave é 401 mesmo sem token CSRF")
    void partnerPostIgnoresCsrf() throws Exception {
        mockMvc.perform(post("/api/partner/events/abc/purchases")).andExpect(status().isUnauthorized())
                .andExpect(content().string("{\"error\":\"unauthorized\"}"));
    }

    @Test
    @DisplayName("[SEC-FND] POST de pessoa exige o token CSRF do cookie XSRF-TOKEN no cabeçalho")
    void peoplePostRequiresCsrf() throws Exception {
        mockMvc.perform(post("/api/auth/login")).andExpect(status().isForbidden());

        // Fluxo real da SPA: o cookie é emitido numa leitura e devolvido no cabeçalho.
        Cookie token = mockMvc.perform(get("/api/public/events")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(token).isNotNull();
        // Com o token certo o CSRF passa e a requisição chega ao controlador da F01 (corpo ausente = 422).
        mockMvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue()))
                .andExpect(status().isUnprocessableContent());
        mockMvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", "outro-valor"))
                .andExpect(status().isForbidden());
    }
}
