package br.com.catraca.identity.domain;

import java.io.Serial;

/** O e-mail já pertence a uma conta (violação de {@code users_email_key}). */
public class EmailAlreadyTakenException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public EmailAlreadyTakenException() {
        super("e-mail já cadastrado");
    }
}
