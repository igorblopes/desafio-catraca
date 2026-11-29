package br.com.catraca.shared.money;

/**
 * Valor em reais representado em centavos inteiros (FND spec §19; AC-FND-006). Nunca usa ponto
 * flutuante. Não admite valores negativos: preços são positivos e a receita começa em zero.
 *
 * @param cents quantidade de centavos
 */
public record Money(long cents) {

    public static final Money ZERO = new Money(0);

    public Money {
        if (cents < 0) {
            throw new IllegalArgumentException("valor monetário não pode ser negativo: " + cents);
        }
    }

    public static Money ofCents(long cents) {
        return new Money(cents);
    }

    /** Soma exata; estouro de {@code long} é erro, nunca valor truncado. */
    public Money plus(Money other) {
        return new Money(Math.addExact(cents, other.cents));
    }

    /** Formato brasileiro fixo, ex.: {@code R$ 1.234,50}. */
    public String format() {
        String reais = Long.toString(cents / 100);
        StringBuilder grouped = new StringBuilder(reais);
        for (int i = reais.length() - 3; i > 0; i -= 3) {
            grouped.insert(i, '.');
        }
        long fraction = cents % 100;
        return "R$ " + grouped + ',' + (fraction < 10 ? "0" : "") + fraction;
    }
}
