package br.com.catraca.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Partner;
import br.com.catraca.identity.api.Role;

/** Contrato de {@code CurrentActor} (C-01; CAP-F01-001; AC-F01-009). */
class SessionCurrentActorTest {

    private final SessionCurrentActor currentActor = new SessionCurrentActor();

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private static void authenticate(Object principal, String role) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority(role))));
    }

    @Test
    @DisplayName("[CAP-F01-001] sem sessão: current vazio; require = 401 (AuthenticationException)")
    void noSession() {
        assertThat(currentActor.current()).isEmpty();
        assertThatThrownBy(() -> currentActor.require(Role.ORGANIZER)).isInstanceOf(AuthenticationException.class);
    }

    @Test
    @DisplayName("[CAP-F01-001] visitante anônimo não é ator")
    void anonymousIsNotActor() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("k", "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        assertThat(currentActor.current()).isEmpty();
    }

    @Test
    @DisplayName("[CAP-F01-001] ator da sessão: id e papel do principal gravado no login")
    void sessionActor() {
        UUID id = UUID.randomUUID();
        authenticate(new SessionPrincipal(id, Role.ORGANIZER), "ROLE_ORGANIZER");
        assertThat(currentActor.current()).contains(new Actor(id, Role.ORGANIZER));
        assertThat(currentActor.require(Role.ORGANIZER)).isEqualTo(new Actor(id, Role.ORGANIZER));
    }

    @Test
    @DisplayName("[CAP-F01-002] papel errado = 403 (AccessDeniedException)")
    void wrongRole() {
        authenticate(new SessionPrincipal(UUID.randomUUID(), Role.PARTICIPANT), "ROLE_PARTICIPANT");
        assertThatThrownBy(() -> currentActor.require(Role.ORGANIZER)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("[AC-F01-009] parceiro ou principal estranho nunca vira ator de pessoa")
    void otherPrincipalsAreIgnored() {
        authenticate(new Partner(UUID.randomUUID()), "ROLE_PARTNER");
        assertThat(currentActor.current()).isEmpty();
        authenticate("alguem@example.com", "ROLE_ORGANIZER");
        assertThat(currentActor.current()).isEmpty();
    }
}
