package br.com.catraca.payments.application;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.com.catraca.payments.persistence.PaymentJobRepository;
import br.com.catraca.tickets.api.spi.CardDecision;
import br.com.catraca.tickets.api.spi.PaymentScheduler;

/** Agenda o pagamento na transação da compra (T-04): ingresso e job nascem no mesmo commit. */
@Component
class JobPaymentScheduler implements PaymentScheduler {

    private final PaymentJobRepository jobs;

    JobPaymentScheduler(PaymentJobRepository jobs) {
        this.jobs = jobs;
    }

    @Override
    public void schedule(UUID ticketId, CardDecision decision) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("PaymentScheduler exige a transação da compra");
        }
        Objects.requireNonNull(ticketId, "ticketId");
        if (decision == null || !decision.valid()) {
            throw new IllegalArgumentException("só cartões válidos são agendados");
        }
        jobs.insert(ticketId, decision.last4(), decision.outcome(), decision.delay());
    }
}
