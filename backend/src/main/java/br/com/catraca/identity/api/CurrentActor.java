package br.com.catraca.identity.api;

import java.util.Optional;

/** Ator da requisição atual (C-01). Implementação real na F01. */
public interface CurrentActor {

    Optional<Actor> current();

    /**
     * @return o ator, se autenticado com o papel pedido
     * @throws org.springframework.security.core.AuthenticationException sem ator autenticado
     * @throws org.springframework.security.access.AccessDeniedException com outro papel
     */
    Actor require(Role role);
}
