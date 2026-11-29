package br.com.catraca.events.api;

import java.util.Arrays;

/** Estados do evento (representação interna; architecture.md §15.1). */
public enum EventStatus {
    DRAFT("draft"),
    PUBLISHED("published"),
    CANCELLED("cancelled");

    private final String value;

    EventStatus(String value) {
        this.value = value;
    }

    /** Valor persistido em {@code events.status}. */
    public String value() {
        return value;
    }

    public static EventStatus fromValue(String value) {
        return Arrays.stream(values()).filter(s -> s.value.equals(value)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("status de evento desconhecido: " + value));
    }
}
