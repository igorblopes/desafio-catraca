package br.com.catraca.identity.application;

import java.util.Optional;

import org.springframework.stereotype.Component;

import br.com.catraca.identity.api.Partner;
import br.com.catraca.identity.api.PartnerAuthenticator;
import br.com.catraca.identity.domain.PartnerKeyHash;
import br.com.catraca.identity.persistence.JdbcPartnerCredentials;

/**
 * Implementação real de {@link PartnerAuthenticator} (C-02, CAP-F01-003): SHA-256 da chave
 * comparado com {@code partner_credentials.key_hash} de um parceiro ativo. A chave em claro não é
 * guardada nem registrada. Substitui o provisório {@code DenyAllPartnerAuthenticator} da FND.
 */
@Component
class HashedPartnerAuthenticator implements PartnerAuthenticator {

    /** Limite defensivo: nenhuma chave válida é tão longa, e assim o hash tem custo limitado. */
    static final int MAX_KEY_LENGTH = 256;

    private final JdbcPartnerCredentials credentials;

    HashedPartnerAuthenticator(JdbcPartnerCredentials credentials) {
        this.credentials = credentials;
    }

    @Override
    public Optional<Partner> authenticate(String rawKey) {
        if (rawKey == null || rawKey.isBlank() || rawKey.length() > MAX_KEY_LENGTH) {
            return Optional.empty();
        }
        return credentials.findActiveIdByKeyHash(PartnerKeyHash.of(rawKey)).map(Partner::new);
    }
}
