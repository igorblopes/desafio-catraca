package br.com.catraca.events.domain;

import java.io.Serial;

/** Operação de gestão recusada por regra de negócio; o evento não é alterado. */
public class EventRejectedException extends RuntimeException {

    /** Motivos estáveis, expostos como código de erro na API interna (F02 spec §20). */
    public enum Reason {
        /** Evento inexistente ou de outro organizador: os dois casos são indistinguíveis (ADR-008). */
        NOT_FOUND("not_found"),
        /** Evento cancelado não é editado nem publicado (INV-006). */
        EVENT_CANCELLED("event_cancelled"),
        /** Nova lotação menor que as vagas ocupadas (INV-001, R03). */
        CAPACITY_BELOW_OCCUPIED("capacity_below_occupied"),
        /** Transição não prevista, ex.: publicar evento já publicado. */
        INVALID_TRANSITION("invalid_transition");

        private final String code;

        Reason(String code) {
            this.code = code;
        }

        public String code() {
            return code;
        }
    }

    @Serial
    private static final long serialVersionUID = 1L;

    private final Reason reason;

    public EventRejectedException(Reason reason) {
        super(reason.code());
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
