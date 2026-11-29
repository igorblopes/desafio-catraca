package br.com.catraca.payments.persistence;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.catraca.tickets.api.spi.PaymentOutcome;

/**
 * SQL de {@code payment_jobs}, a fila persistida dos pagamentos (ADR-005). Guarda só os 4 últimos
 * dígitos do cartão. Uma linha por ingresso ({@code ticket_id} é a chave primária).
 */
@Component
public class PaymentJobRepository {

    /** Job lido (e travado) pelo worker. */
    public record PaymentJob(UUID ticketId, String cardLast4, PaymentOutcome outcome, Instant dueAt, int attempts) {
    }

    private final JdbcClient jdbc;

    PaymentJobRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** {@code due_at} relativo ao {@code now()} da transação, o mesmo instante de {@code tickets.created_at}. */
    public void insert(UUID ticketId, String cardLast4, PaymentOutcome outcome, Duration delay) {
        jdbc.sql("""
                        insert into payment_jobs (ticket_id, card_last4, simulated_outcome, due_at)
                        values (:ticketId, :last4, :outcome, now() + (:delayMs * interval '1 millisecond'))""")
                .param("ticketId", ticketId)
                .param("last4", cardLast4)
                .param("outcome", outcome.value())
                .param("delayMs", delay.toMillis())
                .update();
    }

    /**
     * Próximo job vencido, travado até o fim da transação; {@code SKIP LOCKED} garante que dois
     * workers (ou duas instâncias) nunca peguem o mesmo job.
     */
    public Optional<PaymentJob> claimNextDue() {
        return jdbc.sql("""
                        select ticket_id, card_last4, simulated_outcome, due_at, attempts
                          from payment_jobs
                         where state = 'scheduled' and due_at <= clock_timestamp()
                         order by due_at
                         limit 1
                           for update skip locked""")
                .query((rs, n) -> new PaymentJob(rs.getObject("ticket_id", UUID.class), rs.getString("card_last4"),
                        PaymentOutcome.fromValue(rs.getString("simulated_outcome")),
                        rs.getObject("due_at", OffsetDateTime.class).toInstant(), rs.getInt("attempts")))
                .optional();
    }

    /** Fecha o job; só altera um job ainda {@code scheduled}. */
    public boolean markDone(UUID ticketId, String note) {
        return jdbc.sql("""
                        update payment_jobs set state = 'done', processed_at = clock_timestamp(), result_note = :note
                         where ticket_id = :ticketId and state = 'scheduled'""")
                .param("note", note)
                .param("ticketId", ticketId)
                .update() == 1;
    }

    /** Registra uma falha técnica; o job continua {@code scheduled} e é tentado de novo. */
    public int registerFailure(UUID ticketId) {
        return jdbc.sql("""
                        update payment_jobs set attempts = attempts + 1
                         where ticket_id = :ticketId and state = 'scheduled'
                        returning attempts""")
                .param("ticketId", ticketId)
                .query(Integer.class)
                .optional()
                .orElse(0);
    }
}
