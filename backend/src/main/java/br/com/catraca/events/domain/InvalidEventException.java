package br.com.catraca.events.domain;

import java.io.Serial;
import java.util.List;

/** Dados de evento inválidos (422 {@code invalid_request}); nada é persistido. */
public class InvalidEventException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient List<String> fields;

    public InvalidEventException(List<String> fields) {
        super("dados de evento inválidos: " + fields);
        this.fields = List.copyOf(fields);
    }

    public List<String> fields() {
        return fields;
    }
}
