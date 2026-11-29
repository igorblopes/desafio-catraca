package br.com.catraca.payments.domain;

import java.util.Optional;
import java.util.regex.Pattern;

import br.com.catraca.tickets.api.spi.PaymentOutcome;

/**
 * Tabela oficial do gateway simulado (brief; F03 spec §8). Função pura do número do cartão:
 *
 * <pre>
 * final 0001 → aprovado, rápido   final 0003 → aprovado, lento
 * final 0002 → recusado, rápido   final 0004 → recusado, lento
 * qualquer outro final            → recusado, rápido
 * </pre>
 *
 * Cartão válido = exatamente 16 dígitos ({@code ^[0-9]{16}$}); Luhn, bandeira, validade e CVV não
 * são exigidos (o exemplo do brief, {@code 4000000000000001}, é aceito).
 */
public final class SimulatedGatewayRules {

    private static final Pattern VALID = Pattern.compile("^[0-9]{16}$");

    /** Velocidade da resposta: define a faixa de atraso configurada. */
    public enum Speed { FAST, SLOW }

    /** Resultado e velocidade de um cartão válido. */
    public record Rule(PaymentOutcome outcome, Speed speed) {
    }

    private SimulatedGatewayRules() {
    }

    public static boolean isValid(String cardNumber) {
        return cardNumber != null && VALID.matcher(cardNumber).matches();
    }

    /** Vazio para cartão inválido. */
    public static Optional<Rule> classify(String cardNumber) {
        if (!isValid(cardNumber)) {
            return Optional.empty();
        }
        return Optional.of(switch (last4(cardNumber)) {
            case "0001" -> new Rule(PaymentOutcome.APPROVED, Speed.FAST);
            case "0002" -> new Rule(PaymentOutcome.DECLINED, Speed.FAST);
            case "0003" -> new Rule(PaymentOutcome.APPROVED, Speed.SLOW);
            case "0004" -> new Rule(PaymentOutcome.DECLINED, Speed.SLOW);
            default -> new Rule(PaymentOutcome.DECLINED, Speed.FAST);
        });
    }

    public static String last4(String cardNumber) {
        return cardNumber.substring(cardNumber.length() - 4);
    }
}
