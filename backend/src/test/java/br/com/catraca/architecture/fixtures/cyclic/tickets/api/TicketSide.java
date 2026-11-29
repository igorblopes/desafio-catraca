package br.com.catraca.architecture.fixtures.cyclic.tickets.api;

/** Fixture de teste de arquitetura (não é código de produto). */
public class TicketSide {
    public Object other() {
        return new br.com.catraca.architecture.fixtures.cyclic.events.api.EventSide();
    }
}
