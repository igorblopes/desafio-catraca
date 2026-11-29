package br.com.catraca.tickets.domain;

import java.util.Map;
import java.util.Optional;

import br.com.catraca.tickets.api.TicketStatus;

/**
 * Tabela imutável de transições de status (ADR-006). Tudo o que não está aqui é proibido.
 *
 * <p>Check-in não é transição de status (INV-015): é permitido só em {@code confirmed} e uma vez,
 * ver {@link #allowsCheckIn}.
 */
public final class TicketTransitions {

    private static final Map<TicketTrigger, Map<TicketStatus, TicketStatus>> TABLE = Map.of(
            TicketTrigger.APPROVAL, Map.of(TicketStatus.PENDING, TicketStatus.CONFIRMED),
            TicketTrigger.DECLINE, Map.of(TicketStatus.PENDING, TicketStatus.DECLINED),
            TicketTrigger.EVENT_CANCELLATION, Map.of(
                    TicketStatus.PENDING, TicketStatus.CANCELLED,
                    TicketStatus.CONFIRMED, TicketStatus.REFUNDED));

    private TicketTransitions() {
    }

    /** Destino da transição, ou vazio se a combinação não muda o status. */
    public static Optional<TicketStatus> destination(TicketStatus from, TicketTrigger trigger) {
        return Optional.ofNullable(TABLE.getOrDefault(trigger, Map.of()).get(from));
    }

    public static boolean allowsCheckIn(TicketStatus status) {
        return status == TicketStatus.CONFIRMED;
    }

    /** Estado de onde sai um gatilho com um único ponto de partida (aprovação e recusa). */
    public static TicketStatus singleOrigin(TicketTrigger trigger) {
        Map<TicketStatus, TicketStatus> row = TABLE.getOrDefault(trigger, Map.of());
        if (row.size() != 1) {
            throw new IllegalArgumentException("o gatilho " + trigger + " não tem origem única");
        }
        return row.keySet().iterator().next();
    }
}
