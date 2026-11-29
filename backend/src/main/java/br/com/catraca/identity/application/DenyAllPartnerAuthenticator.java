package br.com.catraca.identity.application;

import java.util.Optional;

import org.springframework.stereotype.Component;

import br.com.catraca.identity.api.Partner;
import br.com.catraca.identity.api.PartnerAuthenticator;

/** Provisório da fundação: recusa toda chave. A F01 substitui esta classe. */
@Component
class DenyAllPartnerAuthenticator implements PartnerAuthenticator {

    @Override
    public Optional<Partner> authenticate(String rawKey) {
        return Optional.empty();
    }
}
