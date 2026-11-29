package br.com.catraca.identity.application;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;

/**
 * Implementação real de {@link CurrentActor} (C-01, CAP-F01-001): o ator é o
 * {@link SessionPrincipal} gravado na sessão pelo login. Parâmetros, cabeçalhos e corpo da
 * requisição nunca são lidos, então o cliente não consegue escolher outro ator (AC-F01-009).
 * Substitui o provisório {@code DenyAllCurrentActor} da FND.
 */
@Component
class SessionCurrentActor implements CurrentActor {

    private static final Logger log = LoggerFactory.getLogger(SessionCurrentActor.class);

    @Override
    public Optional<Actor> current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof SessionPrincipal p) {
            return Optional.of(new Actor(p.id(), p.role()));
        }
        return Optional.empty();
    }

    @Override
    public Actor require(Role role) {
        Actor actor = current().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("sem sessão"));
        if (actor.role() != role) {
            log.info("authz.denied actorId={} required={} actual={}", actor.id(), role, actor.role());
            throw new AccessDeniedException("papel não permitido");
        }
        return actor;
    }
}
