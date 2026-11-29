package br.com.catraca.partnerapi.web;

import java.util.Optional;
import java.util.UUID;

/** Id vindo da URL: só a forma canônica do UUID vale; o resto é tratado como inexistente (OPEN-P-10). */
final class PartnerIds {

    private PartnerIds() {
    }

    static Optional<UUID> parse(String raw) {
        try {
            UUID id = UUID.fromString(raw);
            return id.toString().equalsIgnoreCase(raw) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
