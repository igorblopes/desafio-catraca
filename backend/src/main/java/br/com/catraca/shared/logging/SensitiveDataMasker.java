package br.com.catraca.shared.logging;

import java.util.regex.Pattern;

/**
 * Mascara dados sensíveis em textos de log (FND spec §23; security.md §8): número de cartão,
 * chave de parceiro, senha, sessão e token CSRF.
 */
public final class SensitiveDataMasker {

    /** 16 dígitos seguidos ou em grupos separados por espaço ou hífen; preserva os 4 últimos. */
    private static final Pattern CARD =
            Pattern.compile("(?<![0-9A-Za-z-])(?:\\d[ -]?){12}(\\d{4})(?![0-9A-Za-z-])");

    /** {@code chave=valor}, {@code chave: valor} ou {@code "chave":"valor"} para nomes sensíveis. */
    private static final Pattern SECRET = Pattern.compile(
            "(?i)(\"?(?:x-api-key|api[-_]?key|password|senha|jsessionid|x-xsrf-token|xsrf-token|csrf[-_]?token"
                    + "|catraca_seed_partner_key|authorization|cookie)\"?\\s*[=:]\\s*\"?)([^\\s\",;&}]+)");

    private SensitiveDataMasker() {
    }

    public static String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = CARD.matcher(text).replaceAll("************$1");
        return SECRET.matcher(masked).replaceAll("$1***");
    }
}
