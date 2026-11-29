package br.com.catraca.architecture.fixtures.layers.tickets.web;

/** Fixture de teste de arquitetura (não é código de produto): JDBC fora de persistence. */
public class TicketController {
    public void write(org.springframework.jdbc.core.simple.JdbcClient jdbc) {
        jdbc.sql("select 1").query(Integer.class).single();
    }
}
