package br.com.catraca.identity.domain;

import java.util.UUID;

import br.com.catraca.identity.api.Role;

/**
 * Conta de pessoa como está em {@code users}. Uso interno do módulo: o hash nunca sai do
 * {@code identity} (respostas HTTP usam {@code AccountView}).
 */
public record UserAccount(UUID id, String name, String email, String passwordHash, Role role) {

    @Override
    public String toString() {
        return "UserAccount[id=" + id + ", role=" + role + "]";
    }
}
