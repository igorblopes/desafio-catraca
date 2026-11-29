package br.com.catraca.tickets.domain;

/** Gera candidatos a código de ingresso; a unicidade é garantida pelo banco. */
@FunctionalInterface
public interface TicketCodeGenerator {

    String next();
}
