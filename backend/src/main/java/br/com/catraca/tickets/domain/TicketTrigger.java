package br.com.catraca.tickets.domain;

/** Gatilhos que podem agir sobre um ingresso (architecture.md §15.3). */
public enum TicketTrigger {
    APPROVAL,
    DECLINE,
    EVENT_CANCELLATION,
    CHECK_IN
}
