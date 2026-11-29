package br.com.catraca.tickets.domain;

import java.security.SecureRandom;

/** Códigos de 8 caracteres em base32 Crockford, sem I, L, O e U (DIV-P04-06). */
public final class CrockfordTicketCodeGenerator implements TicketCodeGenerator {

    static final String ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
    static final int LENGTH = 8;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String next() {
        char[] code = new char[LENGTH];
        for (int i = 0; i < LENGTH; i++) {
            code[i] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
        }
        return new String(code);
    }
}
