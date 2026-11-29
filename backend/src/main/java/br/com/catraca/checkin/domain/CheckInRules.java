package br.com.catraca.checkin.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import br.com.catraca.checkin.api.CheckInOutcome;
import br.com.catraca.events.api.EventStatus;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;

/**
 * Precedência R10 como função pura (TASK-F05-002; F05 spec §8). A primeira condição verdadeira
 * decide; {@link CheckInOutcome#ENTRY_ALLOWED} aqui significa "elegível": quem registra a entrada é
 * o serviço, pelo UPDATE condicional, e só ele devolve a saída ao organizador.
 */
public final class CheckInRules {

    /** Limite de tamanho do código informado (F05 spec §23). */
    public static final int MAX_CODE_LENGTH = 32;

    private CheckInRules() {
    }

    /**
     * @param ticket ingresso encontrado pelo código (vazio se não existe)
     * @param eventId evento da página de gestão
     * @param eventStatus status do evento lido sob lock
     */
    public static CheckInOutcome decide(Optional<TicketView> ticket, UUID eventId, EventStatus eventStatus) {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(eventStatus, "eventStatus");
        if (ticket.isEmpty() || !eventId.equals(ticket.get().eventId())) {
            return CheckInOutcome.INVALID_FOR_EVENT;
        }
        if (eventStatus == EventStatus.CANCELLED) {
            return CheckInOutcome.EVENT_CANCELLED;
        }
        TicketView t = ticket.get();
        if (t.status() != TicketStatus.CONFIRMED) {
            return CheckInOutcome.NOT_CONFIRMED;
        }
        if (t.checkedIn()) {
            return CheckInOutcome.ALREADY_USED;
        }
        return CheckInOutcome.ENTRY_ALLOWED;
    }

    /**
     * Normaliza o código informado: remove espaços nas pontas e passa a maiúsculas (os códigos
     * gerados pela F03 são Crockford base32 em maiúsculas).
     *
     * @return vazio se o código estiver ausente, em branco ou maior que {@link #MAX_CODE_LENGTH}
     */
    public static Optional<String> normalizeCode(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String code = raw.strip().toUpperCase(Locale.ROOT);
        if (code.isEmpty() || code.length() > MAX_CODE_LENGTH) {
            return Optional.empty();
        }
        return Optional.of(code);
    }
}
