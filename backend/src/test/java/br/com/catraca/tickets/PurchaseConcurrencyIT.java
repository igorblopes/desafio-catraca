package br.com.catraca.tickets;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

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

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.concurrency.ConcurrentExecution.Outcome;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.PurchaseService;

/**
 * G4 — concorrência do núcleo de compra contra PostgreSQL real, com transações e conexões
 * independentes (uma thread por compra) e largada coordenada ({@link ConcurrentExecution}).
 * Cobre AC-F03-018 (TS-F03-009, N=20), XAC-F02-F03-007 (CONC-04) e os cenários da etapa 7.33.
 * O fluxo HTTP oficial pela API de parceiros (CONC-01/02) é do contrato da F04.
 */
@IntegrationTest
@Tag("concurrency")
class PurchaseConcurrencyIT {

    private static final Logger log = LoggerFactory.getLogger(PurchaseConcurrencyIT.class);
    private static final Duration ROUND_TIMEOUT = Duration.ofSeconds(60);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private PurchaseService purchases;
    @Autowired
    private EventLocks locks;
    @Autowired
    private TransactionTemplate tx;

    private PurchaseFixtures f;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
    }

    @Test
    @DisplayName("[TS-F03-009][CT-F03-018][CONC] 30 compras simultâneas, lotação 5, N=20 eventos novos: 5 aceitas e 25 esgotadas em todas")
    void thirtyConcurrentPurchasesForFiveSeatsTwentyRounds() throws Exception {
        List<UUID> accepted = new ArrayList<>();
        for (int round = 1; round <= 20; round++) {
            UUID event = f.publishedEvent(5);
            List<UUID> buyers = new ArrayList<>();
            for (int i = 0; i < 30; i++) {
                buyers.add(f.fixtures().user("participant"));
            }
            var run = ConcurrentExecution.run(30, ROUND_TIMEOUT,
                    i -> () -> purchases.purchase(PurchaseCommand.storefront(event, buyers.get(i), card("0001"))));

            Map<String, Long> byKind = run.countBy(o -> kind(o));
            log.info("conc.round round={} eventId={} result={} elapsedMs={} startSkewMs={}", round, event, byKind,
                    run.elapsed().toMillis(), run.maxStartSkewNanos() / 1_000_000);
            assertThat(run.errors()).as("erros inesperados na rodada %d", round).isEmpty();
            assertThat(byKind).as("rodada %d", round).containsExactlyInAnyOrderEntriesOf(
                    Map.of("Accepted", 5L, "SoldOut", 25L));
            assertThat(f.tickets(event)).isEqualTo(5);
            assertThat(f.occupied(event)).isEqualTo(5);
            assertThat(f.jobs(event)).isEqualTo(5);
            assertThat(availableSeats(event)).isZero();
            run.outcomes().stream().filter(o -> o.value() instanceof PurchaseResult.Accepted)
                    .map(o -> ((PurchaseResult.Accepted) o.value()).ticket().id()).forEach(accepted::add);
        }
        // Depois do gateway (aprovação rápida, perfil test): os 100 aceitos ficam confirmed; nada além.
        PurchaseFixtures.await(() -> countStatus(accepted, "confirmed") == accepted.size(), Duration.ofSeconds(30),
                "todos os aceitos confirmados");
        assertThat(accepted).hasSize(100).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("[CT-F03-018][CONC] pela vitrine: 30 participantes, lotação 5, dois eventos novos: 5 x 202 e 25 x 409 sold_out")
    void thirtyConcurrentStorefrontPurchasesTwoEvents() throws Exception {
        List<Account> buyers = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            buyers.add(f.participant());
        }
        for (int round = 1; round <= 2; round++) {
            UUID event = f.publishedEvent(5);
            var run = ConcurrentExecution.run(30, ROUND_TIMEOUT, i -> () -> f.purchase(buyers.get(i), event, "0001"));
            Map<Integer, Long> byStatus = run.countBy(o -> o.value() == null ? -1 : o.value().status());
            log.info("conc.storefront round={} eventId={} result={}", round, event, byStatus);
            assertThat(run.errors()).isEmpty();
            assertThat(byStatus).containsExactlyInAnyOrderEntriesOf(Map.of(202, 5L, 409, 25L));
            assertThat(run.outcomes().stream().map(Outcome::value).filter(r -> r.status() == 409)
                    .map(r -> r.field("error"))).containsOnly("sold_out");
            List<String> acceptedIds = run.outcomes().stream().map(Outcome::value).filter(r -> r.status() == 202)
                    .map(r -> r.field("ticketId")).toList();
            assertThat(jdbc.queryForList("select id::text from tickets where event_id = ?", String.class, event))
                    .containsExactlyInAnyOrderElementsOf(acceptedIds);
            assertThat(f.occupied(event)).isEqualTo(5);
            PurchaseFixtures.await(() -> confirmedIn(event) == 5, Duration.ofSeconds(15), "5 confirmados");
            assertThat(f.occupied(event)).isEqualTo(5);
        }
    }

    @Test
    @DisplayName("[CONC][R07] duas compras para a última vaga, 30 repetições: exatamente uma aceita")
    void twoPurchasesForLastSeat() throws Exception {
        for (int round = 0; round < 30; round++) {
            UUID event = f.publishedEvent(1);
            UUID a = f.fixtures().user("participant");
            UUID b = f.fixtures().user("participant");
            var run = ConcurrentExecution.run(2, ROUND_TIMEOUT, i -> () -> purchases.purchase(
                    PurchaseCommand.storefront(event, i == 0 ? a : b, card("0003"))));
            assertThat(run.errors()).isEmpty();
            assertThat(run.countBy(PurchaseConcurrencyIT::kind))
                    .containsExactlyInAnyOrderEntriesOf(Map.of("Accepted", 1L, "SoldOut", 1L));
            assertThat(f.tickets(event)).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("[CONC-04][XAC-F02-F03-007] compra x redução de lotação 10 para 8 com 8 ocupadas: nunca lotação 8 com 9 ocupadas")
    void purchaseRacesWithCapacityReduction() throws Exception {
        int editFirst = 0;
        int purchaseFirst = 0;
        for (int round = 0; round < 20; round++) {
            Account org = f.organizer();
            UUID event = f.publishedEvent(org.id(), 10, 10_000);
            for (int i = 0; i < 8; i++) {
                f.fixtures().ticket(event, i % 2 == 0 ? "pending" : "confirmed");
            }
            UUID buyer = f.fixtures().user("participant");
            var run = ConcurrentExecution.run(2, ROUND_TIMEOUT, i -> () -> i == 0
                    ? purchases.purchase(PurchaseCommand.storefront(event, buyer, card("0003")))
                    : org.session().put("/api/organizer/events/" + event, eventBody(8, 10_000)));
            assertThat(run.errors()).isEmpty();
            int capacity = f.capacity(event);
            int occupied = f.occupied(event);
            Object purchase = run.outcomes().get(0).value();
            Response edit = (Response) run.outcomes().get(1).value();
            assertThat(occupied).as("ocupadas <= lotação").isLessThanOrEqualTo(capacity);
            if (capacity == 8) {
                editFirst++;
                assertThat(edit.status()).isEqualTo(200);
                assertThat(purchase).isInstanceOf(PurchaseResult.SoldOut.class);
                assertThat(occupied).isEqualTo(8);
            } else {
                purchaseFirst++;
                assertThat(capacity).isEqualTo(10);
                assertThat(purchase).isInstanceOf(PurchaseResult.Accepted.class);
                assertThat(edit.status()).isEqualTo(409);
                assertThat(edit.field("error")).isEqualTo("capacity_below_occupied");
                assertThat(occupied).isEqualTo(9);
            }
        }
        log.info("conc.capacity_race editFirst={} purchaseFirst={}", editFirst, purchaseFirst);
        assertThat(editFirst + purchaseFirst).isEqualTo(20);
    }

    @Test
    @DisplayName("[CT-F03-022][CONC-04] 20 compras e redução da lotação para 5 no meio, 5 eventos: em nenhuma amostra ocupadas > lotação")
    void manyPurchasesWithReductionSampled() throws Exception {
        for (int round = 0; round < 5; round++) {
            Account org = f.organizer();
            UUID event = f.publishedEvent(org.id(), 10, 10_000);
            List<UUID> buyers = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                buyers.add(f.fixtures().user("participant"));
            }
            AtomicBoolean sampling = new AtomicBoolean(true);
            AtomicReference<String> violation = new AtomicReference<>();
            List<int[]> samples = new ArrayList<>();
            CompletableFuture<Void> sampler = CompletableFuture.runAsync(() -> {
                while (sampling.get()) {
                    Map<String, Object> s = jdbc.queryForMap("""
                            select capacity, (select count(*) from tickets t where t.event_id = e.id
                                                and t.status in ('pending','confirmed')) as occupied
                              from events e where id = ?""", event);
                    int cap = ((Number) s.get("capacity")).intValue();
                    int occ = ((Number) s.get("occupied")).intValue();
                    synchronized (samples) {
                        samples.add(new int[] { cap, occ });
                    }
                    if (occ > cap) {
                        violation.set("ocupadas " + occ + " > lotação " + cap);
                    }
                    sleepMillis(5);
                }
            });
            var run = ConcurrentExecution.run(21, ROUND_TIMEOUT, i -> () -> i == 10
                    ? org.session().put("/api/organizer/events/" + event, eventBody(5, 10_000))
                    : purchases.purchase(PurchaseCommand.storefront(event, buyers.get(i < 10 ? i : i - 1), card("0003"))));
            sampling.set(false);
            sampler.get(10, TimeUnit.SECONDS);
            assertThat(run.errors()).isEmpty();
            assertThat(violation.get()).isNull();
            assertThat(samples).isNotEmpty();
            int capacity = f.capacity(event);
            assertThat(f.occupied(event)).isLessThanOrEqualTo(capacity);
            for (var o : run.outcomes()) {
                if (o.value() instanceof Response r) {
                    assertThat(r.status()).isIn(200, 409);
                } else {
                    assertThat(o.value()).isInstanceOfAny(PurchaseResult.Accepted.class, PurchaseResult.SoldOut.class);
                }
            }
            log.info("conc.capacity_sampled round={} finalCapacity={} occupied={} samples={}", round, capacity,
                    f.occupied(event), samples.size());
        }
    }

    @Test
    @DisplayName("[CONC][R03] compras concorrentes com alteração de preço: cada ingresso tem um dos preços vigentes, nunca outro")
    void purchasesRaceWithPriceChange() throws Exception {
        Account org = f.organizer();
        UUID event = f.publishedEvent(org.id(), 30, 10_000);
        List<UUID> buyers = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            buyers.add(f.fixtures().user("participant"));
        }
        var run = ConcurrentExecution.run(21, ROUND_TIMEOUT, i -> () -> i == 10
                ? org.session().put("/api/organizer/events/" + event, eventBody(30, 15_000))
                : purchases.purchase(PurchaseCommand.storefront(event, buyers.get(i < 10 ? i : i - 1), card("0003"))));
        assertThat(run.errors()).isEmpty();
        assertThat(((Response) run.outcomes().get(10).value()).status()).isEqualTo(200);
        List<Long> prices = jdbc.queryForList("select price_cents from tickets where event_id = ?", Long.class, event);
        assertThat(prices).hasSize(20).allMatch(p -> p == 10_000L || p == 15_000L);
        // Depois da alteração confirmada, toda compra nova paga o preço novo.
        UUID late = f.fixtures().user("participant");
        var after = purchases.purchase(PurchaseCommand.storefront(event, late, card("0003")));
        assertThat(((PurchaseResult.Accepted) after).ticket().priceCents()).isEqualTo(15_000L);
        log.info("conc.price_race at10000={} at15000={}", prices.stream().filter(p -> p == 10_000L).count(),
                prices.stream().filter(p -> p == 15_000L).count());
    }

    @Test
    @DisplayName("[CONC][R08] recusa liberando a vaga enquanto outras compras tentam: nunca mais ocupadas que a lotação")
    void releaseRacesWithNewPurchases() throws Exception {
        UUID event = f.publishedEvent(1);
        UUID first = ((PurchaseResult.Accepted) purchases.purchase(
                PurchaseCommand.storefront(event, f.fixtures().user("participant"), card("0002")))).ticket().id();
        List<UUID> buyers = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            buyers.add(f.fixtures().user("participant"));
        }
        List<PurchaseResult> results = new ArrayList<>();
        long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
        while (System.nanoTime() < deadline && results.stream().noneMatch(r -> r instanceof PurchaseResult.Accepted)) {
            var run = ConcurrentExecution.run(10, ROUND_TIMEOUT,
                    i -> () -> purchases.purchase(PurchaseCommand.storefront(event, buyers.get(i), card("0003"))));
            assertThat(run.errors()).isEmpty();
            run.outcomes().forEach(o -> results.add(o.value()));
            assertThat(f.occupied(event)).isLessThanOrEqualTo(1);
        }
        assertThat(f.status(first)).isEqualTo("declined");
        assertThat(results.stream().filter(r -> r instanceof PurchaseResult.Accepted)).hasSize(1);
        assertThat(f.occupied(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[CONC][P1] eventos diferentes não se bloqueiam: compra em B conclui enquanto A está travado")
    void differentEventsAreIndependent() throws Exception {
        UUID a = f.publishedEvent(5);
        UUID b = f.publishedEvent(5);
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            assertThat(locks.lockForUpdate(a)).isPresent();
            locked.countDown();
            try {
                release.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }));
        assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();
        long start = System.nanoTime();
        var onB = purchases.purchase(PurchaseCommand.storefront(b, f.fixtures().user("participant"), card("0003")));
        Duration took = Duration.ofNanos(System.nanoTime() - start);
        CompletableFuture<PurchaseResult> onA = CompletableFuture.supplyAsync(() -> purchases.purchase(
                PurchaseCommand.storefront(a, f.fixtures().user("participant"), card("0003"))));
        sleepMillis(300);
        assertThat(onA).as("compra em A espera o lock de A").isNotDone();
        release.countDown();
        holder.get(10, TimeUnit.SECONDS);
        assertThat(onB).isInstanceOf(PurchaseResult.Accepted.class);
        assertThat(took).isLessThan(Duration.ofSeconds(1));
        assertThat(onA.get(10, TimeUnit.SECONDS)).isInstanceOf(PurchaseResult.Accepted.class);
    }

    private static String kind(Outcome<PurchaseResult> o) {
        return o.value() == null ? "error" : o.value().getClass().getSimpleName();
    }

    private int availableSeats(UUID event) {
        Integer cap = jdbc.queryForObject("select capacity from events where id = ?", Integer.class, event);
        return Math.max(0, cap - f.occupied(event));
    }

    private int confirmedIn(UUID event) {
        Integer n = jdbc.queryForObject("select count(*) from tickets where event_id = ? and status = 'confirmed'",
                Integer.class, event);
        return n == null ? 0 : n;
    }

    private int countStatus(List<UUID> ids, String status) {
        Integer n = jdbc.queryForObject("select count(*) from tickets where id = any(?) and status = ?", Integer.class,
                ids.toArray(UUID[]::new), status);
        return n == null ? 0 : n;
    }

    private static String eventBody(int capacity, long priceCents) {
        String startsAt = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        return "{\"name\":\"Evento\",\"startsAt\":\"" + startsAt + "\",\"venue\":\"Local\",\"capacity\":" + capacity
                + ",\"priceCents\":" + priceCents + "}";
    }

    private static void sleepMillis(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
