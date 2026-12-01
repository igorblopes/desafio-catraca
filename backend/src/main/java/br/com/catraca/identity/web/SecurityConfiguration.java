package br.com.catraca.identity.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

import br.com.catraca.identity.api.PartnerAuthenticator;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Regras de acesso por prefixo de rota (features/README §3.4; security.md). Fechada na fundação:
 * as features criam rotas sob estes prefixos e <strong>não editam</strong> esta classe. A checagem
 * de dono do recurso fica no serviço de cada feature.
 */
@Configuration(proxyBeanMethods = false)
// A seed por comando roda sem servidor web: ali não existe HttpSecurity.
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfiguration {

    /**
     * Cadeia 1: parceiros. Sem sessão e sem CSRF; só a chave de API.
     *
     * <p>"Sem sessão" vale também para a sessão de uma pessoa que chegue no mesmo pedido (cookie
     * {@code JSESSIONID}): a cadeia não cria, não lê e não troca essa sessão. Declarar a política
     * de criação liga o {@code SessionManagementFilter}, cuja proteção padrão contra fixação de
     * sessão trocava o id da sessão existente a cada chamada autenticada pela chave e invalidava o
     * id antigo (F-H21-01). A chave é enviada a cada pedido e não há login a proteger, então a
     * troca de id fica desligada aqui; a cadeia de pessoas continua com a proteção padrão.
     */
    @Bean
    @Order(1)
    SecurityFilterChain partnerChain(HttpSecurity http, PartnerAuthenticator partners) throws Exception {
        return http.securityMatcher("/api/partner/**")
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                        .sessionFixation(fixation -> fixation.none()))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new PartnerKeyFilter(partners), AnonymousAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a.anyRequest().hasRole("PARTNER"))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> writePartnerUnauthorized(res))
                        .accessDeniedHandler((req, res, ex) -> writePartnerUnauthorized(res)))
                .build();
    }

    /** Cadeia 2: pessoas. Sessão por cookie e CSRF no padrão de SPA (cookie XSRF-TOKEN). */
    @Bean
    @Order(2)
    SecurityFilterChain peopleChain(HttpSecurity http) throws Exception {
        return http.securityMatcher("/api/**")
                .csrf(csrf -> csrf.spa())
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/organizer/**").hasRole("ORGANIZER")
                        .requestMatchers("/api/me/**").hasRole("PARTICIPANT")
                        .requestMatchers("/api/auth/me", "/api/auth/logout").authenticated()
                        // Demais rotas de /api/auth e /api/public são abertas; rota inexistente = 404.
                        .anyRequest().permitAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> write(res, HttpServletResponse.SC_UNAUTHORIZED,
                                "{\"error\":\"unauthorized\",\"message\":\"Autenticação necessária.\"}"))
                        .accessDeniedHandler((req, res, ex) -> write(res, HttpServletResponse.SC_FORBIDDEN,
                                "{\"error\":\"forbidden\",\"message\":\"Acesso negado.\"}")))
                .build();
    }

    /** Contrato fixo da API de parceiros: corpo exatamente {@code {"error":"unauthorized"}}. */
    private static void writePartnerUnauthorized(HttpServletResponse response) throws IOException {
        write(response, HttpServletResponse.SC_UNAUTHORIZED, "{\"error\":\"unauthorized\"}");
    }

    private static void write(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));
    }
}
