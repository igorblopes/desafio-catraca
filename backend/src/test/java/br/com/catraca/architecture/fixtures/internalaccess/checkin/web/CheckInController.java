package br.com.catraca.architecture.fixtures.internalaccess.checkin.web;

/** Fixture de teste de arquitetura (não é código de produto). */
public class CheckInController {
    public Object repository() {
        return new br.com.catraca.architecture.fixtures.internalaccess.tickets.persistence.TicketRepository();
    }
}
