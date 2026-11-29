package br.com.catraca.identity.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Dados de cadastro de participante já validados e normalizados (B-F01-01). O papel não faz
 * parte destes dados: o cadastro público sempre cria {@code participant} (AC-F01-005).
 *
 * @param name nome sem espaços nas pontas, 1 a 100 caracteres
 * @param email e-mail normalizado (minúsculas)
 * @param password senha em claro, só em memória até virar hash
 */
public record Registration(String name, String email, String password) {

    public static final int NAME_MAX = 100;
    public static final int PASSWORD_MIN = 8;
    /** Limite do BCrypt: bytes além de 72 seriam ignorados silenciosamente. */
    public static final int PASSWORD_MAX_BYTES = 72;

    /**
     * Valida e normaliza a entrada.
     *
     * @throws InvalidRegistrationException com a lista de campos inválidos
     */
    public static Registration of(String rawName, String rawEmail, String rawPassword) {
        List<String> invalid = new ArrayList<>();
        String name = rawName == null ? null : rawName.strip();
        if (name == null || name.isEmpty() || name.length() > NAME_MAX) {
            invalid.add("name");
        }
        String email = EmailAddress.normalize(rawEmail);
        if (!EmailAddress.isValid(email)) {
            invalid.add("email");
        }
        if (rawPassword == null || rawPassword.length() < PASSWORD_MIN
                || rawPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            invalid.add("password");
        }
        if (!invalid.isEmpty()) {
            throw new InvalidRegistrationException(invalid);
        }
        return new Registration(name, email, rawPassword);
    }

    /** Nunca expõe a senha em {@code toString} (logs, mensagens de exceção). */
    @Override
    public String toString() {
        return "Registration[name=" + name + ", email=<omitido>, password=<omitida>]";
    }
}
