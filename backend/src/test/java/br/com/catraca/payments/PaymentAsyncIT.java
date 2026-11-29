package br.com.catraca.payments;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.payments.application.PaymentResultProcessor;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.PurchaseService;

/**
 * ASYNC-01..06 com o worker real e PostgreSQL real, no perfil {@code test} (faixas reduzidas:
 * rápida 100–300 ms, lenta 1–2 s; polling 100 ms). Os tempos oficiais (2–4 s e 30–40 s) são
 * medidos pelo GATE-17 (ASYNC-07) no ambiente efêmero, nunca aqui.
 */
@IntegrationTest
@Tag("async")
class PaymentAsyncIT {

    private static final Duration FAST_DEADLINE = Duration.ofSeconds(5);
    private static final Duration SLOW_DEADLINE = Duration.ofSeconds(10);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private PurchaseService purchases;

    private PurchaseFixtures f;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
    }

    private UUID buy(UUID event, String last4) {
        var r = purchases.purchase(PurchaseCommand.storefront(event, f.fixtures().user("participant"), card(last4)));
        assertThat(r).isInstanceOf(PurchaseResult.Accepted.class);
        return ((PurchaseResult.Accepted) r).ticket().id();
    }

    private String note(UUID ticket) {
        return jdbc.queryForObject("select coalesce(result_note, '') from payment_jobs where ticket_id = ?",
                String.class, ticket);
    }

    private String jobState(UUID ticket) {
        return jdbc.queryForObject("select state from payment_jobs where ticket_id = ?", String.class, ticket);
    }

    @Test
    @DisplayName("[ASYNC-01][CT-F03-006] final 0001: pending na resposta, confirmed pelo worker; vaga continua ocupada")
    void fastApproval() {
        UUID event = f.publishedEvent(3);
        UUID t = buy(event, "0001");
        assertThat(f.status(t)).isEqualTo("pending");
        f.awaitStatus(t, "confirmed", FAST_DEADLINE);
        assertThat(note(t)).isEqualTo("applied_approved");
        assertThat(jobState(t)).isEqualTo("done");
        assertThat(f.occupied(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[ASYNC-01][CT-F03-007][R08] final 0002: declined pelo worker e a vaga volta a ficar disponível")
    void fastDeclineReleasesSeat() {
        UUID event = f.publishedEvent(1);
        UUID t = buy(event, "0002");
        assertThat(f.occupied(event)).isEqualTo(1);
        var soldOut = purchases.purchase(PurchaseCommand.storefront(event, f.fixtures().user("participant"), card("0001")));
        assertThat(soldOut).isInstanceOf(PurchaseResult.SoldOut.class);
        f.awaitStatus(t, "declined", FAST_DEADLINE);
        assertThat(note(t)).isEqualTo("applied_declined");
        assertThat(f.occupied(event)).isZero();
        assertThat(buy(event, "0001")).isNotNull();
    }

    @Test
    @DisplayName("[ASYNC-02][CT-F03-008] final 0003: continua pending durante o atraso lento e depois é confirmed")
    void slowApproval() {
        UUID event = f.publishedEvent(3);
        UUID t = buy(event, "0003");
        assertThat(f.status(t)).isEqualTo("pending");
        // Faixa lenta do perfil test começa em 1 s.
        sleep(600);
        assertThat(f.status(t)).isEqualTo("pending");
        assertThat(jobState(t)).isEqualTo("scheduled");
        f.awaitStatus(t, "confirmed", SLOW_DEADLINE);
    }

    @Test
    @DisplayName("[ASYNC-03][CT-F03-009] final 0004: recusa lenta; pending durante o atraso, depois declined e vaga liberada")
    void slowDecline() {
        UUID event = f.publishedEvent(1);
        UUID t = buy(event, "0004");
        sleep(600);
        assertThat(f.status(t)).isEqualTo("pending");
        assertThat(f.occupied(event)).isEqualTo(1);
        f.awaitStatus(t, "declined", SLOW_DEADLINE);
        assertThat(f.occupied(event)).isZero();
    }

    @Test
    @DisplayName("[ASYNC-01][CT-F03-010] outro final (0099): recusa rápida")
    void otherEndingDeclinesFast() {
        UUID event = f.publishedEvent(1);
        UUID t = buy(event, "0099");
        f.awaitStatus(t, "declined", FAST_DEADLINE);
    }

    @Test
    @DisplayName("[ASYNC-04][CT-F03-002] pagamento lento não atrasa o rápido: 0001 comprado depois de cinco 0003 confirma antes deles")
    void slowDoesNotBlockFast() {
        UUID event = f.publishedEvent(10);
        List<UUID> slow = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            slow.add(buy(event, "0003"));
        }
        UUID fast = buy(event, "0001");
        f.awaitStatus(fast, "confirmed", FAST_DEADLINE);
        assertThat(slow).allMatch(t -> "pending".equals(f.status(t)));
        for (UUID t : slow) {
            f.awaitStatus(t, "confirmed", SLOW_DEADLINE);
        }
    }

    @Test
    @DisplayName("[ASYNC-04][7.24] cinco compras 0001 simultâneas: todas aceitas e todas confirmed dentro do prazo")
    void fiveConcurrentFastApprovals() throws Exception {
        UUID event = f.publishedEvent(10);
        List<UUID> buyers = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            buyers.add(f.fixtures().user("participant"));
        }
        var run = ConcurrentExecution.run(5, Duration.ofSeconds(30),
                i -> () -> purchases.purchase(PurchaseCommand.storefront(event, buyers.get(i), card("0001"))));
        assertThat(run.errors()).isEmpty();
        List<UUID> ids = run.outcomes().stream().map(o -> ((PurchaseResult.Accepted) o.value()).ticket().id()).toList();
        for (UUID t : ids) {
            f.awaitStatus(t, "confirmed", FAST_DEADLINE);
        }
        assertThat(f.occupied(event)).isEqualTo(5);
    }

    @Test
    @DisplayName("[ASYNC-05][CT-F03-017][R09] resposta tardia sobre ingresso cancelled ou refunded é ignorada (fixture SQL)")
    void lateResponseIgnoredForCancelledAndRefunded() {
        UUID event = f.publishedEvent(5);
        UUID cancelled = buy(event, "0003");
        UUID refunded = buy(event, "0004");
        // Fixture do estado que a F06 produzirá: o ingresso sai de pending antes da resposta do gateway.
        jdbc.update("update tickets set status = 'cancelled' where id = ?", cancelled);
        jdbc.update("update tickets set status = 'refunded' where id = ?", refunded);
        PurchaseFixtures.await(() -> "done".equals(jobState(cancelled)) && "done".equals(jobState(refunded)),
                SLOW_DEADLINE, "jobs processados");
        assertThat(f.status(cancelled)).isEqualTo("cancelled");
        assertThat(f.status(refunded)).isEqualTo("refunded");
        assertThat(note(cancelled)).isEqualTo(PaymentResultProcessor.IGNORED_NOT_PENDING);
        assertThat(note(refunded)).isEqualTo(PaymentResultProcessor.IGNORED_NOT_PENDING);
        assertThat(f.occupied(event)).isZero();
    }

    @Test
    @DisplayName("[ASYNC-05][CT-F03-017] idempotência: o mesmo resultado reentregue não muda status nem ocupação")
    void redeliveredResultIsIdempotent() {
        UUID event = f.publishedEvent(2);
        UUID approved = buy(event, "0001");
        UUID declined = buy(event, "0002");
        f.awaitStatus(approved, "confirmed", FAST_DEADLINE);
        f.awaitStatus(declined, "declined", FAST_DEADLINE);
        // Reentrega: o job volta a scheduled e vencido (como se a confirmação do processamento se perdesse).
        jdbc.update("update payment_jobs set state = 'scheduled', result_note = null, processed_at = null, due_at = now() "
                + "where ticket_id in (?, ?)", approved, declined);
        // Para o recusado, a reentrega de uma recusa não pode "liberar" a vaga de novo; um terceiro ocupa a vaga.
        UUID third = buy(event, "0003");
        PurchaseFixtures.await(() -> "done".equals(jobState(approved)) && "done".equals(jobState(declined)),
                FAST_DEADLINE, "reentregas processadas");
        assertThat(f.status(approved)).isEqualTo("confirmed");
        assertThat(f.status(declined)).isEqualTo("declined");
        assertThat(note(approved)).isEqualTo(PaymentResultProcessor.IGNORED_NOT_PENDING);
        assertThat(note(declined)).isEqualTo(PaymentResultProcessor.IGNORED_NOT_PENDING);
        assertThat(f.status(third)).isEqualTo("pending");
        assertThat(f.occupied(event)).isEqualTo(2);
    }

    @Test
    @DisplayName("[ASYNC-06][CT-F03-020] recuperação: job vencido há tempo (reinício) é processado no próximo ciclo")
    void overdueJobIsRecovered() {
        UUID event = f.publishedEvent(2);
        UUID t = buy(event, "0003");
        jdbc.update("update payment_jobs set due_at = now() - interval '10 minutes' where ticket_id = ?", t);
        f.awaitStatus(t, "confirmed", FAST_DEADLINE);
    }

    @Test
    @DisplayName("[ASYNC][P2] nenhuma transação fica aberta durante o atraso do gateway")
    void noTransactionHeldDuringDelay() {
        UUID event = f.publishedEvent(10);
        List<UUID> slow = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            slow.add(buy(event, "0004"));
        }
        sleep(800);
        Map<String, Object> activity = jdbc.queryForMap("""
                select count(*) filter (where state like 'idle in transaction%'
                                          and now() - state_change > interval '500 milliseconds') as idle_tx,
                       count(*) filter (where wait_event_type = 'Lock') as waiting
                  from pg_stat_activity where datname = current_database() and pid <> pg_backend_pid()""");
        assertThat(((Number) activity.get("idle_tx")).intValue()).isZero();
        assertThat(((Number) activity.get("waiting")).intValue()).isZero();
        assertThat(slow).allMatch(t -> "pending".equals(f.status(t)));
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
