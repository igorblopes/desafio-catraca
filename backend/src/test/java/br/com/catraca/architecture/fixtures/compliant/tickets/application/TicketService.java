package br.com.catraca.architecture.fixtures.compliant.tickets.application;

/** Fixture de teste de arquitetura (não é código de produto). */
public class TicketService {
    public long priceOf(br.com.catraca.architecture.fixtures.compliant.events.api.EventQueries events) {
        return events.price().cents();
    }
}
