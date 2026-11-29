package br.com.catraca.checkin.api;

/**
 * Saídas da precedência R10 (F05 spec §8), na ordem de avaliação, com as mensagens
 * <strong>literais</strong> do brief. Este é o único lugar das mensagens: o backend as devolve na
 * resposta e a interface só as exibe (não recalcula nem traduz).
 */
public enum CheckInOutcome {
    /** Ordem 1: código inexistente ou de outro evento. */
    INVALID_FOR_EVENT("Ingresso inválido para este evento"),
    /** Ordem 2: evento cancelado. */
    EVENT_CANCELLED("Evento cancelado"),
    /** Ordem 3: ingresso com status diferente de {@code confirmed}. */
    NOT_CONFIRMED("Ingresso não confirmado"),
    /** Ordem 4: ingresso {@code confirmed} com {@code checkedIn = true}. */
    ALREADY_USED("Ingresso já utilizado"),
    /** Ordem 5: nenhuma condição anterior; só esta saída marca {@code checkedIn}. */
    ENTRY_ALLOWED("Entrada liberada");

    private final String message;

    CheckInOutcome(String message) {
        this.message = message;
    }

    /** Mensagem exibida ao organizador, exatamente como no brief. */
    public String message() {
        return message;
    }
}
