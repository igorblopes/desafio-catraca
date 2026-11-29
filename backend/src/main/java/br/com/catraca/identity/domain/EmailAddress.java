package br.com.catraca.identity.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalização e validação de e-mail. O banco exige {@code email = lower(email)}
 * ({@code users_email_lowercase_check}); a mesma normalização é usada no cadastro, no login e na
 * seed, então a restrição {@code UNIQUE(email)} vale para qualquer variação de caixa.
 */
public final class EmailAddress {

    /** Formato pragmático: um "@", sem espaços, domínio com ponto. Até 254 caracteres (RFC 5321). */
    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    static final int MAX_LENGTH = 254;

    private EmailAddress() {
    }

    /** Remove espaços das pontas e converte para minúsculas; {@code null} continua {@code null}. */
    public static String normalize(String raw) {
        return raw == null ? null : raw.strip().toLowerCase(Locale.ROOT);
    }

    /** Verdadeiro para um e-mail já normalizado com formato aceito. */
    public static boolean isValid(String normalized) {
        return normalized != null && normalized.length() <= MAX_LENGTH && FORMAT.matcher(normalized).matches();
    }
}
