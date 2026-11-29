package br.com.catraca.architecture.fixtures.layers.checkin.application;

/** Fixture de teste de arquitetura (não é código de produto): usa o repositório de escrita. */
public class CheckInShortcut {
    public Object repository() {
        return new br.com.catraca.architecture.fixtures.layers.tickets.persistence.TicketWriteRepository();
    }
}
