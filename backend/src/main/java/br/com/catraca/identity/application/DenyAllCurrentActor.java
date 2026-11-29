package br.com.catraca.identity.application;

import java.util.Optional;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Component;

import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;

/** Provisório da fundação: nega tudo. A F01 substitui esta classe pela leitura da sessão. */
@Component
class DenyAllCurrentActor implements CurrentActor {

    @Override
    public Optional<Actor> current() {
        return Optional.empty();
    }

    @Override
    public Actor require(Role role) {
        throw new AuthenticationCredentialsNotFoundException("nenhum ator autenticado");
    }
}
