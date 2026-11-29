package br.com.catraca.identity.application;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

import br.com.catraca.identity.api.Role;

/**
 * O que fica guardado na sessão HTTP depois do login: só o id e o papel lidos do banco. Sem
 * e-mail, nome, senha ou hash. É a única fonte do {@code CurrentActor}.
 */
public record SessionPrincipal(UUID id, Role role) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Usado pelo Spring Security como nome do principal (ex.: em eventos); nunca o e-mail. */
    @Override
    public String toString() {
        return id.toString();
    }
}
