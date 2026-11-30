package br.com.catraca.cancellation;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.cancellation.api.CancellationResult;
import br.com.catraca.cancellation.api.CancellationResult.Cancelled;
import br.com.catraca.cancellation.api.EventCancellationService;
import br.com.catraca.events.api.EventLocks;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.partner.PartnerClient;
import br.com.catraca.support.partner.PartnerClient.Reply;
import br.com.catraca.support.partner.PartnerFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketLifecycle;

/**
 * Cancelamento concorrente com compras (vitrine e API), pagamentos, check-ins, edições e outro
 * cancelamento, por HTTP real, transações e conexões independentes e PostgreSQL real (TASK-F06-008;
 * TS-F06-005; CONC-06, CONC-09, CONC-10; XAC-F03-F06-005; XAC-M-007; CP-F06-04).
 *
 * <p>As rajadas dão evidência empírica; os testes "ordem controlada" seguram o lock da operação
 * concorrente numa transação do próprio teste e mostram que o cancelamento espera o commit dela
 * (serialização pelo lock da linha do evento, não por espera artificial). Perfil {@code test}.
 */
@IntegrationTest
@Tag("concurrency")
class CancellationConcurrencyIT {

    private static final Logger log = LoggerFactory.getLogger(CancellationConcurrencyIT.class);
    private static final Duration ROUND = Duration.ofSeconds(60);
    private static final Duration SETTLE = Duration.ofSeconds(15);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private TransactionTemplate tx;
    @Autowired
    private EventLocks locks;
    @Autowired
    private TicketLifecycle lifecycle;
    @Autowired
    private EventCancellationService cancellation;

    private PurchaseFixtures f;
    private Fixtures fx;
    private PartnerClient api;
    private String key;
    private Account organizer;
    private Account participant;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        fx = f.fixtures();
        api = new PartnerClient(port);
        key = new PartnerFixtures(jdbc).partner().key();
        organizer = f.organizer();
        participant = f.participant();
    }

    private List<BrowserSession> sessions(Account account, int n) {
        return IntStream.range(0, n).mapToObj(i -> {
            BrowserSession s = new BrowserSession(port);
            assertThat(s.login(account.email(), PurchaseFixtures.PASSWORD).status()).isEqualTo(200);
            return s;
        }).toList();
    }

    private Response cancel(BrowserSession session, UUID event) {
        return session.post("/api/organizer/events/" + event + "/cancel", null);
    }

    private int count(String sql, Object... args) {
        Integer n = jdbc.queryForObject(sql, Integer.class, args);
        return n == null ? 0 : n;
    }

    private int active(UUID event) {
        return count("select count(*) from tickets where event_id = ? and status in ('pending','confirmed')", event);
    }

    private void awaitJobsDone(UUID event) {
        PurchaseFixtures.await(() -> count("""
                select count(*) from payment_jobs j join tickets t on t.id = j.ticket_id
                 where t.event_id = ? and j.state <> 'done'""", event) == 0, SETTLE, "jobs do evento " + event);
    }

    /** Cada ingresso terminou no destino coerente com o resultado do job (ordem serial válida). */
    private void assertTicketsMatchJobs(UUID event) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select t.status, j.simulated_outcome, j.result_note
                  from tickets t join payment_jobs j on j.ticket_id = t.id where t.event_id = ?""", event);
        for (Map<String, Object> r : rows) {
            String status = (String) r.get("status");
            boolean ignored = "ignored_not_pending".equals(r.get("result_note"));
            switch (status) {
                case "cancelled" -> assertThat(ignored).as("cancelado antes do pagamento: job ignorado %s", r).isTrue();
                case "refunded" -> {
                    assertThat(r).as("confirmado antes do cancelamento").containsEntry("simulated_outcome", "approved");
                    assertThat(ignored).as("job aplicado antes do cancelamento %s", r).isFalse();
                }
                case "declined" -> {
                    assertThat(r).as("recusado antes do cancelamento").containsEntry("simulated_outcome", "declined");
                    assertThat(ignored).as("job aplicado antes do cancelamento %s", r).isFalse();
                }
                default -> throw new AssertionError("status ativo depois do cancelamento: " + r);
            }
        }
    }

    @Test
    @DisplayName("[TS-F06-005][CT-F06-015][CONC-06][XAC-F03-F06-005] 3 eventos: 30 compras (15 vitrine, 15 API) com cancelamento no meio: 202 ou 404 event_not_available; nenhum ativo ao final; nenhum 5xx")
    void purchasesRaceWithCancel() throws Exception {
        for (int round = 1; round <= 3; round++) {
            UUID event = f.publishedEvent(organizer.id(), 50, 10_000);
            List<BrowserSession> buyers = sessions(participant, 15);
            BrowserSession owner = sessions(organizer, 1).get(0);
            int cancelAt = 15;
            var run = ConcurrentExecution.run(31, ROUND, i -> () -> {
                if (i == cancelAt) {
                    Response r = cancel(owner, event);
                    return "cancel " + r.status();
                }
                String last4 = i % 2 == 0 ? "0001" : "0003";
                if (i < 15) {
                    Response r = f.purchase(new PurchaseFixtures.Account(participant.id(), participant.email(), buyers.get(i)),
                            event, last4);
                    return "web " + r.status() + (r.status() == 202 ? "" : " " + r.field("error"));
                }
                Reply r = api.purchase(key, event, "rajada@example.com", card(last4));
                return "api " + r.status() + (r.status() == 202 ? "" : " " + r.field("error"));
            });
            Map<String, Long> byResult = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
            log.info("conc.cancel.purchases round={} result={} elapsedMs={} startSkewUs={}", round, byResult,
                    run.elapsed().toMillis(), run.maxStartSkewNanos() / 1_000);
            assertThat(run.errors()).isEmpty();
            assertThat(byResult).containsEntry("cancel 200", 1L);
            assertThat(byResult.keySet()).allMatch(k -> k.equals("cancel 200") || k.endsWith(" 202")
                    || k.endsWith(" 404 event_not_available"), "só 202 ou 404 event_not_available");
            long accepted = byResult.entrySet().stream().filter(e -> e.getKey().endsWith(" 202"))
                    .mapToLong(Map.Entry::getValue).sum();
            assertThat(f.tickets(event)).as("cada 202 é um ingresso; nenhum 404 criou ingresso").isEqualTo((int) accepted);
            assertThat(active(event)).as("nenhum pending/confirmed logo após o commit").isZero();
            awaitJobsDone(event);
            assertThat(active(event)).as("nem depois das respostas do gateway").isZero();
            assertTicketsMatchJobs(event);
        }
    }

    @Test
    @DisplayName("[TS-F06-005][CONC-09] 5 rodadas: cancelamento durante a janela de vencimento de 10 pagamentos (0001 e 0002): cada ingresso coerente com a ordem efetiva; nenhum reativado")
    void paymentsRaceWithCancel() throws Exception {
        for (int round = 1; round <= 5; round++) {
            UUID event = f.publishedEvent(organizer.id(), 20, 10_000);
            for (int i = 0; i < 10; i++) {
                assertThat(f.purchase(participant, event, i % 3 == 0 ? "0002" : "0001").status()).isEqualTo(202);
            }
            // Os jobs vencem entre 100 e 300 ms depois da compra (perfil test): cancela no meio.
            Thread.sleep(80L + 40L * round);
            Response r = cancel(organizer.session(), event);
            assertThat(r.status()).as(r.body()).isEqualTo(200);
            assertThat(active(event)).isZero();
            awaitJobsDone(event);
            assertThat(active(event)).isZero();
            assertTicketsMatchJobs(event);
            log.info("conc.cancel.payments round={} response={} final={}", round, r.body(), jdbc.queryForList(
                    "select status, count(*) from tickets where event_id = ? group by status", event));
            assertThat(r.json()).containsEntry("confirmedRefunded",
                    count("select count(*) from tickets where event_id = ? and status = 'refunded'", event))
                    .containsEntry("pendingCancelled",
                            count("select count(*) from tickets where event_id = ? and status = 'cancelled'", event));
        }
    }

    @Test
    @DisplayName("[TS-F06-005][CT-F06-016][CONC-10][XAC-M-007] 10 rodadas: cancelamento e 5 check-ins simultâneos: \"Entrada liberada\" só antes do commit (ingresso refunded com checked_in); depois, \"Evento cancelado\"")
    void checkInsRaceWithCancel() throws Exception {
        for (int round = 1; round <= 10; round++) {
            UUID event = f.publishedEvent(organizer.id(), 20, 10_000);
            List<UUID> tickets = new ArrayList<>();
            List<String> codes = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                UUID t = fx.ticket(event, "confirmed");
                jdbc.update("update tickets set code = upper(code) where id = ?", t);
                tickets.add(t);
                codes.add(jdbc.queryForObject("select code from tickets where id = ?", String.class, t));
            }
            List<BrowserSession> doors = sessions(organizer, 6);
            var run = ConcurrentExecution.run(6, ROUND, i -> () -> {
                if (i == 5) {
                    return "cancel " + cancel(doors.get(5), event).status();
                }
                Response r = doors.get(i).post("/api/organizer/events/" + event + "/check-ins",
                        "{\"code\":\"" + codes.get(i) + "\"}");
                return r.status() == 200 ? r.field("message") : "HTTP " + r.status();
            });
            Map<String, Long> byResult = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
            log.info("conc.cancel.checkins round={} result={} startSkewUs={}", round, byResult,
                    run.maxStartSkewNanos() / 1_000);
            assertThat(run.errors()).isEmpty();
            assertThat(byResult).containsEntry("cancel 200", 1L);
            for (var o : run.outcomes()) {
                if (o.index() == 5) {
                    continue;
                }
                Map<String, Object> row = jdbc.queryForMap("select status, checked_in from tickets where id = ?",
                        tickets.get(o.index()));
                assertThat(row.get("status")).isEqualTo("refunded");
                switch (o.value()) {
                    case "Entrada liberada" -> assertThat(row.get("checked_in")).isEqualTo(true);
                    case "Evento cancelado" -> assertThat(row.get("checked_in")).isEqualTo(false);
                    default -> throw new AssertionError("resposta inesperada: " + o.value());
                }
            }
            assertThat(active(event)).isZero();
        }
    }

    @Test
    @DisplayName("[TS-F06-005][CT-F06-017][INV-006] 5 rodadas: cancelamento e 5 PUT (preço e lotação) simultâneos: 200 ou 409 event_cancelled; evento termina cancelado; nenhum 5xx")
    void editsRaceWithCancel() throws Exception {
        for (int round = 1; round <= 5; round++) {
            UUID event = f.publishedEvent(organizer.id(), 20, 10_000);
            List<BrowserSession> editors = sessions(organizer, 6);
            String startsAt = Instant.now().plus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
            var run = ConcurrentExecution.run(6, ROUND, i -> () -> {
                if (i == 5) {
                    return "cancel " + cancel(editors.get(5), event).status();
                }
                String body = "{\"name\":\"Evento\",\"startsAt\":\"" + startsAt + "\",\"venue\":\"Sala\",\"capacity\":"
                        + (30 + i) + ",\"priceCents\":" + (11_000 + i) + "}";
                Response r = editors.get(i).put("/api/organizer/events/" + event, body);
                return "put " + r.status() + (r.status() == 200 ? " " + (11_000 + i) : " " + r.field("error"));
            });
            Map<String, Long> byResult = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
            log.info("conc.cancel.edits round={} result={}", round, byResult);
            assertThat(run.errors()).isEmpty();
            assertThat(byResult).containsEntry("cancel 200", 1L);
            assertThat(byResult.keySet()).allMatch(k -> k.equals("cancel 200") || k.startsWith("put 200 ")
                    || k.equals("put 409 event_cancelled"));
            Map<String, Object> row = jdbc.queryForMap("select status, price_cents from events where id = ?", event);
            assertThat(row.get("status")).isEqualTo("cancelled");
            Set<Long> allowed = new HashSet<>(Set.of(10_000L));
            byResult.keySet().stream().filter(k -> k.startsWith("put 200 "))
                    .forEach(k -> allowed.add(Long.parseLong(k.substring("put 200 ".length()))));
            assertThat(allowed).as("preço final = original ou de um PUT aplicado antes do cancelamento")
                    .contains((Long) row.get("price_cents"));
        }
    }

    @Test
    @DisplayName("[TS-F06-005][CT-F06-002] 10 cancelamentos simultâneos do mesmo evento: um 200 com as contagens, nove 409 not_cancellable; nenhum efeito duplicado")
    void concurrentCancels() throws Exception {
        UUID event = f.publishedEvent(organizer.id(), 20, 10_000);
        for (int i = 0; i < 3; i++) fx.ticket(event, "confirmed");
        for (int i = 0; i < 2; i++) fx.ticket(event, "pending");
        fx.ticket(event, "declined");
        List<BrowserSession> clicks = sessions(organizer, 10);
        var run = ConcurrentExecution.run(10, ROUND, i -> () -> {
            Response r = cancel(clicks.get(i), event);
            return r.status() + " " + (r.status() == 200 ? r.field("pendingCancelled") + "/" + r.field("confirmedRefunded")
                    : r.field("error"));
        });
        Map<String, Long> byResult = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
        log.info("conc.cancel.cancels result={}", byResult);
        assertThat(byResult).containsExactlyInAnyOrderEntriesOf(Map.of("200 2/3", 1L, "409 not_cancellable", 9L));
        assertThat(jdbc.queryForList("select status, count(*) as n from tickets where event_id = ? group by status", event))
                .hasSize(3);
        assertThat(count("select count(*) from tickets where event_id = ? and status = 'refunded'", event)).isEqualTo(3);
        assertThat(count("select count(*) from tickets where event_id = ? and status = 'cancelled'", event)).isEqualTo(2);
        assertThat(count("select count(*) from tickets where event_id = ? and status = 'declined'", event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[ordem controlada] check-in segurando o lock S: o cancelamento espera o commit; ingresso termina refunded com checked_in=true")
    void cancelWaitsForCheckInHoldingShareLock() throws Exception {
        UUID event = f.publishedEvent(organizer.id(), 10, 10_000);
        UUID ticket = fx.ticket(event, "confirmed");
        Actor owner = new Actor(organizer.id(), Role.ORGANIZER);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Optional<CancellationResult>> pending = tx.execute(s -> {
                assertThat(locks.lockForShare(event)).isPresent();
                Future<Optional<CancellationResult>> started = pool.submit(() -> cancellation.cancel(event, owner));
                awaitBlocked(started);
                assertThat(lifecycle.markCheckedIn(ticket)).isTrue();
                return started;
            });
            assertThat(pending.get(10, TimeUnit.SECONDS)).contains(new Cancelled(0, 1));
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForMap("select status, checked_in from tickets where id = ?", ticket))
                .containsEntry("status", "refunded").containsEntry("checked_in", true);
    }

    @Test
    @DisplayName("[ordem controlada] confirmação de pagamento segurando o lock S: o cancelamento espera e estorna o ingresso confirmado")
    void cancelWaitsForPaymentHoldingShareLock() throws Exception {
        UUID event = f.publishedEvent(organizer.id(), 10, 10_000);
        UUID ticket = fx.ticket(event, "pending");
        Actor owner = new Actor(organizer.id(), Role.ORGANIZER);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<Optional<CancellationResult>> pending = tx.execute(s -> {
                assertThat(locks.lockForShare(event)).isPresent();
                Future<Optional<CancellationResult>> started = pool.submit(() -> cancellation.cancel(event, owner));
                awaitBlocked(started);
                assertThat(lifecycle.confirm(ticket)).isTrue();
                return started;
            });
            assertThat(pending.get(10, TimeUnit.SECONDS)).contains(new Cancelled(0, 1));
        } finally {
            pool.shutdownNow();
        }
        assertThat(f.status(ticket)).isEqualTo("refunded");
        // Ordem inversa: depois do commit do cancelamento, a confirmação afeta 0 linhas.
        assertThat(tx.<Boolean>execute(s -> {
            locks.lockForShare(event);
            return lifecycle.confirm(ticket);
        })).isFalse();
        assertThat(f.status(ticket)).isEqualTo("refunded");
    }

    @Test
    @DisplayName("[ordem controlada] compra segurando o lock X: o cancelamento espera e cancela o ingresso criado; compra depois do commit é recusada")
    void cancelWaitsForPurchaseHoldingExclusiveLock() throws Exception {
        UUID event = f.publishedEvent(organizer.id(), 10, 10_000);
        Actor owner = new Actor(organizer.id(), Role.ORGANIZER);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        UUID[] created = new UUID[1];
        try {
            // Mesma sequência da compra (T-01): lock X e criação do pending na mesma transação.
            Future<Optional<CancellationResult>> pending = tx.execute(s -> {
                assertThat(locks.lockForUpdate(event)).isPresent();
                Future<Optional<CancellationResult>> started = pool.submit(() -> cancellation.cancel(event, owner));
                awaitBlocked(started);
                created[0] = lifecycle.createPending(new NewTicket(event, Channel.STOREFRONT, participant.id(), null,
                        null, 10_000)).id();
                return started;
            });
            assertThat(pending.get(10, TimeUnit.SECONDS)).contains(new Cancelled(1, 0));
        } finally {
            pool.shutdownNow();
        }
        assertThat(f.status(created[0])).isEqualTo("cancelled");
        Response late = f.purchase(participant, event, "0001");
        assertThat(late.status()).isEqualTo(404);
        assertThat(late.field("error")).isEqualTo("event_not_available");
        assertThat(f.tickets(event)).as("só o ingresso criado antes do commit").isEqualTo(1);
    }

    /** Observa que a tarefa continua bloqueada (no lock) por 500 ms: não sincroniza nada. */
    private static void awaitBlocked(Future<?> task) {
        long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(500);
        while (System.nanoTime() < until) {
            assertThat(task.isDone()).as("o cancelamento deveria esperar o lock").isFalse();
            Thread.onSpinWait();
        }
    }
}
