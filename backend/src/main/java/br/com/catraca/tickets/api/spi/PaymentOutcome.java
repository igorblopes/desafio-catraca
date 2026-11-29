package br.com.catraca.tickets.api.spi;

/** Resultado de negócio do gateway; recusa não é falha técnica e nunca é repetida. */
public enum PaymentOutcome {
    APPROVED("approved"),
    DECLINED("declined");

    private final String value;

    PaymentOutcome(String value) {
        this.value = value;
    }

    /** Valor persistido em {@code payment_jobs.simulated_outcome}. */
    public String value() {
        return value;
    }

    public static PaymentOutcome fromValue(String value) {
        for (PaymentOutcome outcome : values()) {
            if (outcome.value.equals(value)) {
                return outcome;
            }
        }
        throw new IllegalArgumentException("resultado de pagamento desconhecido: " + value);
    }
}
