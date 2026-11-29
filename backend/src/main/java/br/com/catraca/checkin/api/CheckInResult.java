package br.com.catraca.checkin.api;

import java.util.Objects;
import java.util.UUID;

/**
 * Resultado de negócio de um check-in (F05 spec §19).
 *
 * @param outcome saída da precedência R10
 * @param message mensagem literal correspondente a {@code outcome}
 * @param ticketId ingresso localizado <strong>neste</strong> evento; nulo em {@link CheckInOutcome#INVALID_FOR_EVENT}
 */
public record CheckInResult(CheckInOutcome outcome, String message, UUID ticketId) {

    public CheckInResult {
        Objects.requireNonNull(outcome, "outcome");
        if (!outcome.message().equals(message)) {
            throw new IllegalArgumentException("mensagem não corresponde à saída " + outcome);
        }
        if (outcome == CheckInOutcome.INVALID_FOR_EVENT && ticketId != null) {
            // Ingresso de outro evento não é identificado na resposta (nada sobre ele vaza).
            throw new IllegalArgumentException("INVALID_FOR_EVENT não identifica ingresso");
        }
    }

    public static CheckInResult of(CheckInOutcome outcome, UUID ticketId) {
        return new CheckInResult(outcome, outcome.message(),
                outcome == CheckInOutcome.INVALID_FOR_EVENT ? null : ticketId);
    }
}
