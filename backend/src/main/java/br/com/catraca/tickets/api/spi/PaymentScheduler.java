package br.com.catraca.tickets.api.spi;

import java.util.UUID;

/**
 * Porta declarada por {@code tickets} e implementada por {@code payments} (T-04). Grava o pagamento
 * a processar ({@code payment_jobs}) <strong>na transação da compra</strong>: o job só fica visível
 * ao worker depois do commit que criou o ingresso, e um rollback desfaz os dois juntos.
 *
 * @throws IllegalStateException sem transação ativa
 */
public interface PaymentScheduler {

    void schedule(UUID ticketId, CardDecision decision);
}
