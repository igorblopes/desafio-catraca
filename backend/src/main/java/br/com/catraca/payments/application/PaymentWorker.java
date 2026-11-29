package br.com.catraca.payments.application;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.payments.application.PaymentResultProcessor.Processed;
import br.com.catraca.payments.persistence.PaymentJobRepository;

/**
 * Worker de pagamentos (ADR-005; async-processing.md §3). A cada intervalo de polling processa até
 * {@value #BATCH} jobs vencidos, <strong>um por transação</strong>: nenhuma transação fica aberta
 * durante o atraso simulado (o atraso é só o {@code due_at}), então pagamentos lentos não ocupam
 * thread, conexão nem lock, e um pagamento rápido nunca espera um lento.
 *
 * <p>Recuperação: os jobs estão no banco. Um reinício no meio de uma transação a desfaz; o job
 * continua {@code scheduled} e é processado no próximo ciclo depois da subida. Falha técnica soma
 * {@code attempts} numa transação separada e o job é tentado de novo (sem desistir: um ingresso
 * {@code pending} para sempre prenderia uma vaga). Só roda na aplicação web, não no comando de seed.
 */
@Component
@ConditionalOnWebApplication
@ConditionalOnBooleanProperty(name = "catraca.payments.worker.enabled", matchIfMissing = true)
class PaymentWorker {

    static final int BATCH = 20;
    private static final int ERROR_AFTER_ATTEMPTS = 10;
    private static final Logger log = LoggerFactory.getLogger(PaymentWorker.class);

    private final PaymentResultProcessor processor;
    private final PaymentJobRepository jobs;
    private final TransactionTemplate tx;

    PaymentWorker(PaymentResultProcessor processor, PaymentJobRepository jobs, PlatformTransactionManager transactions) {
        this.processor = processor;
        this.jobs = jobs;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Scheduled(initialDelayString = "${catraca.payments.worker.poll-interval}",
            fixedDelayString = "${catraca.payments.worker.poll-interval}")
    void poll() {
        for (int i = 0; i < BATCH && !Thread.currentThread().isInterrupted(); i++) {
            if (!processNext()) {
                return;
            }
        }
    }

    /** @return {@code false} quando não havia job vencido (ou houve falha técnica). */
    boolean processNext() {
        AtomicReference<UUID> claimed = new AtomicReference<>();
        try {
            Optional<Processed> processed = tx.execute(status -> processor.claim().map(job -> {
                claimed.set(job.ticketId());
                return processor.apply(job);
            }));
            return processed != null && processed.isPresent();
        } catch (RuntimeException e) {
            UUID ticketId = claimed.get();
            int attempts = ticketId == null ? 0 : registerFailure(ticketId);
            if (attempts >= ERROR_AFTER_ATTEMPTS) {
                log.error("payment.error ticketId={} attempts={} type={}", ticketId, attempts, e.getClass().getSimpleName(), e);
            } else {
                log.warn("payment.error ticketId={} attempts={} type={} message={}", ticketId, attempts,
                        e.getClass().getSimpleName(), e.getMessage());
            }
            return false;
        }
    }

    private int registerFailure(UUID ticketId) {
        try {
            Integer attempts = tx.execute(status -> jobs.registerFailure(ticketId));
            return attempts == null ? 0 : attempts;
        } catch (RuntimeException e) {
            log.warn("payment.error_not_recorded ticketId={} type={}", ticketId, e.getClass().getSimpleName());
            return 0;
        }
    }
}
