package br.com.catraca.tickets.api.spi;

/**
 * Porta declarada por {@code tickets} e implementada por {@code payments} (gateway simulado).
 * Chamada <strong>fora</strong> da transação da compra: é barata e não faz I/O.
 */
public interface CardPolicy {

    CardDecision evaluate(String cardNumber);
}
