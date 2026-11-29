package br.com.catraca.events.web;

import java.util.Optional;
import java.util.UUID;

/** Id de evento vindo da URL. Malformado é tratado como inexistente (404), nunca como 400/500. */
final class EventIds {

    private EventIds() {
    }

    static Optional<UUID> parse(String raw) {
        try {
            UUID id = UUID.fromString(raw);
            // UUID.fromString aceita formas abreviadas ("1-1-1-1-1"); só a forma canônica vale.
            return id.toString().equalsIgnoreCase(raw) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
