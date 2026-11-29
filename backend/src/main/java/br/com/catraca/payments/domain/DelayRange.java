package br.com.catraca.payments.domain;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Intervalo fechado de atraso do gateway simulado, com resolução de milissegundos
 * (async-processing.md §3.4). Formato de configuração: {@code <min>..<max>}, cada lado com
 * unidade {@code ms} ou {@code s} (ex.: {@code 2s..4s}, {@code 100ms..300ms}).
 */
public record DelayRange(Duration min, Duration max) {

    private static final Pattern FORMAT = Pattern.compile("^\\s*(\\d+)\\s*(ms|s)\\s*\\.\\.\\s*(\\d+)\\s*(ms|s)\\s*$");

    public DelayRange {
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
        if (min.isNegative() || max.compareTo(min) < 0) {
            throw new IllegalArgumentException("intervalo de atraso inválido: " + min + ".." + max);
        }
    }

    public static DelayRange parse(String text) {
        Matcher m = FORMAT.matcher(Objects.requireNonNull(text, "text").toLowerCase(Locale.ROOT));
        if (!m.matches()) {
            throw new IllegalArgumentException("intervalo de atraso fora do formato <min>..<max> (ms|s): " + text);
        }
        return new DelayRange(duration(m.group(1), m.group(2)), duration(m.group(3), m.group(4)));
    }

    /** Sorteio uniforme em [min, max], em milissegundos. */
    public Duration sample(RandomGenerator random) {
        long lo = min.toMillis();
        long hi = max.toMillis();
        return Duration.ofMillis(lo == hi ? lo : random.nextLong(lo, hi + 1));
    }

    public boolean within(Duration value) {
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    @Override
    public String toString() {
        return min.toMillis() + "ms.." + max.toMillis() + "ms";
    }

    private static Duration duration(String amount, String unit) {
        long n = Long.parseLong(amount);
        return "s".equals(unit) ? Duration.ofSeconds(n) : Duration.ofMillis(n);
    }
}
