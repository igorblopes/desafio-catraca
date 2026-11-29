package br.com.catraca.identity.domain;

import java.io.Serial;
import java.util.List;

/** Cadastro com campos inválidos. Carrega só os nomes dos campos, nunca os valores. */
public class InvalidRegistrationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient List<String> fields;

    public InvalidRegistrationException(List<String> fields) {
        super("campos inválidos: " + String.join(", ", fields));
        this.fields = List.copyOf(fields);
    }

    public List<String> fields() {
        return fields;
    }
}
