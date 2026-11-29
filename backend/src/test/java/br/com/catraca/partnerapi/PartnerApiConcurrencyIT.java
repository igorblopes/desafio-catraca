package br.com.catraca.partnerapi;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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

import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.concurrency.ConcurrentExecution.Outcome;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.partner.PartnerClient;
import br.com.catraca.support.partner.PartnerClient.Reply;
import br.com.catraca.support.partner.PartnerFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;

/**
 * Concorrência pela API de parceiros, por HTTP real (G4): a forma do teste oficial do brief
 * (30 compras simultâneas, lotação 5, duas rodadas em eventos novos; TS-F04-005, XAC-M-005) e a
 * disputa vitrine × API pelas mesmas vagas (TS-F04-006, XAC-M-006). Validação do implementador:
 * a prova oficial no ambiente em containers é o {@code npm run eval:concurrency} (CT-F04-019).
 */
@IntegrationTest
@Tag("concurrency")
class PartnerApiConcurrencyIT {

    private static final Logger log = LoggerFactory.getLogger(PartnerApiConcurrencyIT.class);
    private static final Duration ROUND_TIMEOUT = Duration.ofSeconds(60);
    private static final String SOLD_OUT = "{\"error\":\"sold_out\"}";

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;

    private PurchaseFixtures f;
    private PartnerClient api;
    private String key;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        api = new PartnerClient(port);
        key = new PartnerFixtures(jdbc).partner().key();
    }

    @Test
    @DisplayName("[TS-F04-005][CT-F04-019][CONC-01][CONC-02] 30 compras simultâneas pela API, lotação 5, duas rodadas em eventos novos: 5 x 202 e 25 x 409 sold_out")
    void officialShapeTwoRounds() throws Exception {
        for (int round = 1; round <= 2; round++) {
            UUID event = f.publishedEvent(5);
            var run = ConcurrentExecution.run(30, ROUND_TIMEOUT,
                    i -> () -> api.purchase(key, event, "carga" + i + "@example.com", card("0001")));

            Map<Integer, Long> byStatus = run.countBy(o -> o.value() == null ? -1 : o.value().status());
            log.info("conc.partner round={} eventId={} result={} elapsedMs={}", round, event, byStatus,
                    run.elapsed().toMillis());
            assertThat(run.errors()).isEmpty();
            assertThat(byStatus).as("rodada %d", round).containsExactlyInAnyOrderEntriesOf(Map.of(202, 5L, 409, 25L));
            List<Reply> replies = run.outcomes().stream().map(Outcome::value).toList();
            assertThat(replies.stream().filter(r -> r.status() == 409)).allMatch(r -> SOLD_OUT.equals(r.body()));
            Set<UUID> accepted = new HashSet<>();
            replies.stream().filter(r -> r.status() == 202).forEach(r -> {
                assertThat(r.field("status")).isEqualTo("pending");
                accepted.add(r.ticketId());
            });
            Set<UUID> inDb = new HashSet<>(
                    jdbc.queryForList("select id from tickets where event_id = ?", UUID.class, event));
            assertThat(inDb).as("cada 202 tem um ingresso e vice-versa").isEqualTo(accepted).hasSize(5);

            PurchaseFixtures.await(() -> accepted.stream().allMatch(t -> "confirmed".equals(f.status(t)))
                    && Integer.valueOf(0).equals(api.events(key).event(event).get("availableSeats")),
                    Duration.ofSeconds(10), "5 confirmed e 0 vagas na rodada " + round);
            Reply extra = api.purchase(key, event, "extra@example.com", card("0001"));
            assertThat(extra.status()).isEqualTo(409);
            assertThat(extra.body()).isEqualTo(SOLD_OUT);
        }
    }

    @Test
    @DisplayName("[TS-F04-006][CT-F04-020][CONC-03] vitrine (15) e API (15) disputando lotação 5 em 3 eventos: 5 aceitas no total")
    void storefrontAndPartnerCompete() throws Exception {
        List<Account> participants = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            participants.add(f.participant());
        }
        for (int round = 1; round <= 3; round++) {
            UUID event = f.publishedEvent(5);
            var run = ConcurrentExecution.run(30, ROUND_TIMEOUT, i -> () -> i < 15
                    ? f.purchase(participants.get(i), event, "0001").status()
                    : api.purchase(key, event, "disputa" + i + "@example.com", card("0001")).status());

            Map<Integer, Long> byStatus = run.countBy(o -> o.value() == null ? -1 : o.value());
            log.info("conc.mixed round={} eventId={} result={}", round, event, byStatus);
            assertThat(run.errors()).isEmpty();
            assertThat(byStatus).as("rodada %d", round).containsExactlyInAnyOrderEntriesOf(Map.of(202, 5L, 409, 25L));
            assertThat(f.occupied(event)).isEqualTo(5);
            assertThat(f.tickets(event)).isEqualTo(5);
        }
    }
}
