package br.com.catraca.architecture.fixtures.layers.events.web;

/** Fixture de teste de arquitetura (não é código de produto): web acessando persistence. */
public class EventController {
    public Object repository() {
        return new br.com.catraca.architecture.fixtures.layers.events.persistence.EventRepository();
    }
}
