package br.com.catraca.tickets.api;

import java.util.Arrays;

/** Status do ingresso, com os valores literais da API (brief, "Status do ingresso"). */
public enum TicketStatus {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    DECLINED("declined"),
    CANCELLED("cancelled"),
    REFUNDED("refunded");

    private final String value;

    TicketStatus(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static TicketStatus fromValue(String value) {
        return Arrays.stream(values()).filter(s -> s.value.equals(value)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("status de ingresso desconhecido: " + value));
    }
}
