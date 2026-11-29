package br.com.catraca.identity.application;

import java.util.UUID;

import br.com.catraca.identity.domain.RoleCodes;
import br.com.catraca.identity.domain.UserAccount;

/**
 * Conta como sai pela API ({@code {"id","name","email","role"}}, spec §20). Não tem campo de
 * senha nem de hash, então nenhuma serialização consegue vazá-los.
 */
public record AccountView(UUID id, String name, String email, String role) {

    static AccountView of(UserAccount account) {
        return new AccountView(account.id(), account.name(), account.email(), RoleCodes.code(account.role()));
    }
}
