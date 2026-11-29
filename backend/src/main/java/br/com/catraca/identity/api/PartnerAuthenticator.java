package br.com.catraca.identity.api;

import java.util.Optional;

/** Autentica a chave de parceiro recebida em {@code X-Api-Key} (C-02). Implementação na F01. */
public interface PartnerAuthenticator {

    /** Vazio para chave ausente, inválida ou inativa. A chave nunca é registrada em log. */
    Optional<Partner> authenticate(String rawKey);
}
