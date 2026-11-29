package br.com.catraca.tickets.api;

import java.util.Arrays;

/** Canal de venda. Os dois seguem as mesmas regras (INV-013). */
public enum Channel {
    STOREFRONT("storefront"),
    PARTNER("partner");

    private final String value;

    Channel(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static Channel fromValue(String value) {
        return Arrays.stream(values()).filter(c -> c.value.equals(value)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("canal desconhecido: " + value));
    }
}
