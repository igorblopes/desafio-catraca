package br.com.catraca.tickets.api.spi;

import java.time.Duration;
import java.util.Objects;

/**
 * Decisão do gateway simulado sobre um cartão (F03 spec §19). Só guarda os 4 últimos dígitos: o
 * número completo nunca sai do adaptador de entrada nem é persistido.
 *
 * @param valid {@code false} quando o cartão não tem exatamente 16 dígitos (nada é criado)
 * @param last4 4 últimos dígitos (nulo se inválido)
 * @param outcome resultado que o gateway devolverá (nulo se inválido)
 * @param delay atraso sorteado até a resposta (nulo se inválido)
 */
public record CardDecision(boolean valid, String last4, PaymentOutcome outcome, Duration delay) {

    public static CardDecision invalid() {
        return new CardDecision(false, null, null, null);
    }

    public static CardDecision of(String last4, PaymentOutcome outcome, Duration delay) {
        return new CardDecision(true, Objects.requireNonNull(last4), Objects.requireNonNull(outcome),
                Objects.requireNonNull(delay));
    }
}
