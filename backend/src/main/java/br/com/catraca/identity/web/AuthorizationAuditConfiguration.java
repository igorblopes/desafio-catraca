package br.com.catraca.identity.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.security.authorization.AuthorizationEventPublisher;
import org.springframework.security.authorization.SpringAuthorizationEventPublisher;
import org.springframework.security.authorization.event.AuthorizationDeniedEvent;
import org.springframework.security.core.Authentication;

import br.com.catraca.identity.api.Partner;
import br.com.catraca.identity.application.SessionPrincipal;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Registra {@code authz.denied} (spec §23 e §24) quando a regra de papel por prefixo nega uma
 * requisição. Usa o ponto de extensão do Spring Security (bean {@link AuthorizationEventPublisher})
 * e por isso não edita a {@link SecurityConfiguration} fechada na FND. Nunca registra e-mail,
 * senha, cookie ou chave: só método, rota e id do ator.
 */
@Configuration(proxyBeanMethods = false)
class AuthorizationAuditConfiguration {

    private static final Logger log = LoggerFactory.getLogger("br.com.catraca.identity.authz");

    @Bean
    AuthorizationEventPublisher authorizationEventPublisher(ApplicationEventPublisher publisher) {
        return new SpringAuthorizationEventPublisher(publisher);
    }

    @EventListener
    void onDenied(AuthorizationDeniedEvent<?> event) {
        if (!(event.getObject() instanceof HttpServletRequest request)) {
            return;
        }
        Authentication auth = event.getAuthentication().get();
        Object principal = auth == null ? null : auth.getPrincipal();
        String actor = switch (principal) {
            case SessionPrincipal p -> p.id().toString();
            case Partner p -> "partner:" + p.id();
            case null, default -> "anonymous";
        };
        log.info("authz.denied method={} route={} actorId={}", request.getMethod(), request.getRequestURI(), actor);
    }
}
