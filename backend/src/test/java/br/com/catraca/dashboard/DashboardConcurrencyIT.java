package br.com.catraca.dashboard;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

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

import br.com.catraca.dashboard.api.DashboardQuery;
import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.partner.PartnerClient;
import br.com.catraca.support.partner.PartnerFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Leituras do painel durante escritas concorrentes reais (TASK-F07-006; TS-F07-004; AC-F07-015;
 * CP-F07-01). Cada amostra é um {@link EventMetrics} inteiro, lido por uma instrução: os
 * invariantes são conferidos <em>dentro</em> de cada amostra (nunca contra uma leitura do banco
 * feita em outro instante). Perfil {@code test}.
 */
@IntegrationTest
@Tag("concurrency")
class DashboardConcurrencyIT {

    private static final Logger log = LoggerFactory.getLogger(DashboardConcurrencyIT.class);
    private static final Duration ROUND = Duration.ofSeconds(60);
    private static final Duration SETTLE = Duration.ofSeconds(15);

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private DashboardQuery dashboard;

    private PurchaseFixtures f;
    private PartnerClient api;
    private String key;
    private Account org;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        api = new PartnerClient(port);
        key = new PartnerFixtures(jdbc).partner().key();
        org = f.organizer();
    }

    /** Lê o painel sem parar até {@code stop}, guardando cada amostra. */
    private Future<List<EventMetrics>> sampler(ExecutorService pool, UUID event, AtomicBoolean stop) {
        return pool.submit(() -> {
            List<EventMetrics> samples = new ArrayList<>();
            while (!stop.get()) {
                samples.add(dashboard.metrics(event, org.id()).orElseThrow());
            }
            samples.add(dashboard.metrics(event, org.id()).orElseThrow());
            return samples;
        });
    }

    private static List<EventMetrics> collect(List<Future<List<EventMetrics>>> samplers) throws Exception {
        List<EventMetrics> all = new ArrayList<>();
        for (Future<List<EventMetrics>> s : samplers) {
            all.addAll(s.get(30, TimeUnit.SECONDS));
        }
        return all;
    }

    @Test
    @DisplayName("[TS-F07-004][CT-F07-008][AC-F07-015][XAC-M-008] 30 compras simultâneas pela API (lotação 5) com leituras contínuas: toda amostra coerente; final 5 / 0 / 0 / 0 / 50000 / 0")
    void readsDuringPurchaseBurstAndPayments() throws Exception {
        for (int round = 1; round <= 2; round++) {
            UUID event = f.publishedEvent(org.id(), 5, 10_000);
            AtomicBoolean stop = new AtomicBoolean();
            ExecutorService pool = Executors.newFixedThreadPool(4);
            try {
                List<Future<List<EventMetrics>>> samplers = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    samplers.add(sampler(pool, event, stop));
                }
                var run = ConcurrentExecution.run(30, ROUND, i -> () -> api
                        .purchase(key, event, "carga" + i + "@example.com", card("0001")).status());
                assertThat(run.errors()).isEmpty();
                assertThat(run.countBy(ConcurrentExecution.Outcome::value)).containsEntry(202, 5L)
                        .containsEntry(409, 25L);
                PurchaseFixtures.await(() -> dashboard.metrics(event, org.id()).orElseThrow().confirmed() == 5,
                        SETTLE, "5 confirmados no painel");
                stop.set(true);
                List<EventMetrics> samples = collect(samplers);
                log.info("dashboard.concurrency round={} samples={}", round, samples.size());
                assertThat(samples).hasSizeGreaterThan(10);
                for (EventMetrics m : samples) {
                    assertThat(m.availableSeats()).as("%s", m).isGreaterThanOrEqualTo(0);
                    assertThat(m.pending() + m.confirmed()).as("%s", m).isLessThanOrEqualTo(5);
                    assertThat(m.availableSeats()).as("%s", m).isEqualTo(5 - m.pending() - m.confirmed());
                    assertThat(m.revenueCents()).as("%s", m).isEqualTo(10_000L * m.confirmed());
                    assertThat(m.checkIns()).as("%s", m).isLessThanOrEqualTo(m.confirmed());
                    assertThat(m.refunded()).as("%s", m).isZero();
                }
                assertThat(dashboard.metrics(event, org.id())).contains(new EventMetrics(5, 0, 0, 0, 50_000, 0));
            } finally {
                stop.set(true);
                pool.shutdownNow();
            }
        }
    }

    @Test
    @DisplayName("[TS-F07-004][AC-F07-015][XAC-M-004] leituras durante check-ins e cancelamento simultâneos: cada amostra é o antes ou o depois do cancelamento, nunca uma mistura")
    void readsDuringCheckInsAndCancellation() throws Exception {
        UUID event = f.publishedEvent(org.id(), 5, 10_000);
        List<String> codes = new ArrayList<>();
        Account participant = f.participant();
        for (int i = 0; i < 5; i++) {
            var r = f.purchase(participant, event, "0001");
            assertThat(r.status()).isEqualTo(202);
            f.awaitStatus(UUID.fromString(r.field("ticketId")), "confirmed", SETTLE);
            codes.add(r.field("code"));
        }
        AtomicBoolean stop = new AtomicBoolean();
        ExecutorService pool = Executors.newFixedThreadPool(3);
        ConcurrentLinkedQueue<Integer> statuses = new ConcurrentLinkedQueue<>();
        try {
            List<Future<List<EventMetrics>>> samplers = new ArrayList<>();
            for (int i = 0; i < 3; i++) {
                samplers.add(sampler(pool, event, stop));
            }
            var run = ConcurrentExecution.run(6, ROUND, i -> () -> {
                var r = i == 5 ? org.session().post("/api/organizer/events/" + event + "/cancel", null)
                        : org.session().post("/api/organizer/events/" + event + "/check-ins",
                                "{\"code\":\"" + codes.get(i) + "\"}");
                statuses.add(r.status());
                return r.status();
            });
            assertThat(run.errors()).isEmpty();
            assertThat(statuses).containsOnly(200);
            stop.set(true);
            List<EventMetrics> samples = collect(samplers);
            log.info("dashboard.concurrency cancel samples={}", samples.size());
            for (EventMetrics m : samples) {
                boolean before = m.confirmed() == 5 && m.refunded() == 0 && m.availableSeats() == 0
                        && m.revenueCents() == 50_000;
                boolean after = m.confirmed() == 0 && m.refunded() == 5 && m.availableSeats() == 0
                        && m.revenueCents() == 0 && m.checkIns() == 0;
                assertThat(before || after).as("%s", m).isTrue();
                assertThat(m.pending()).isZero();
                assertThat(m.checkIns()).as("%s", m).isLessThanOrEqualTo(m.confirmed());
            }
            assertThat(dashboard.metrics(event, org.id())).contains(new EventMetrics(0, 0, 0, 0, 0, 5));
        } finally {
            stop.set(true);
            pool.shutdownNow();
        }
    }
}
