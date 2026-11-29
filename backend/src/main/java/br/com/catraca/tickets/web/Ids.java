package br.com.catraca.tickets.web;

import java.util.Optional;
import java.util.UUID;

/** Id vindo da URL: só a forma canônica do UUID vale; o resto é tratado como inexistente. */
final class Ids {

    private Ids() {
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
