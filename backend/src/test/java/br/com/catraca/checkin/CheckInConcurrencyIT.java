package br.com.catraca.checkin;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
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
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.support.concurrency.ConcurrentExecution;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.support.purchases.PurchaseFixtures.Account;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketView;

/**
 * Concorrência do check-in por HTTP real, transações e conexões independentes, PostgreSQL real
 * (TS-F05-003; CONC-05; AC-F05-009; XAC-F03-F05-005; XAC-FND-F05-001; CP-F05-03). A prova não é o
 * valor final de {@code checked_in}, e sim a contagem de respostas "Entrada liberada".
 */
@IntegrationTest
@Tag("concurrency")
class CheckInConcurrencyIT {

    private static final Logger log = LoggerFactory.getLogger(CheckInConcurrencyIT.class);
    private static final Duration ROUND_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration CONFIRMATION = Duration.ofSeconds(10);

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

    private PurchaseFixtures f;
    private Account organizer;
    private Account participant;
    private UUID event;

    @BeforeEach
    void setUp() {
        f = new PurchaseFixtures(jdbc, passwords, port);
        organizer = f.organizer();
        participant = f.participant();
        event = f.publishedEvent(organizer.id(), 50, 10_000);
    }

    private String[] confirmedTicket() {
        var r = f.purchase(participant, event, "0001");
        assertThat(r.status()).isEqualTo(202);
        f.awaitStatus(UUID.fromString(r.field("ticketId")), "confirmed", CONFIRMATION);
        return new String[] { r.field("ticketId"), r.field("code") };
    }

    private String checkIn(BrowserSession session, String code) {
        var r = session.post("/api/organizer/events/" + event + "/check-ins", "{\"code\":\"" + code + "\"}");
        return r.status() == 200 ? r.field("message") : "HTTP " + r.status();
    }

    private Map<String, Object> row(String ticketId) {
        return jdbc.queryForMap("select status, price_cents, checked_in, checked_in_at from tickets where id = ?::uuid",
                ticketId);
    }

    /** Uma rodada: N check-ins simultâneos do mesmo código, cada um em sessão própria do organizador. */
    private Map<String, Long> round(int n, String[] ticket) throws Exception {
        List<BrowserSession> sessions = java.util.stream.IntStream.range(0, n).mapToObj(i -> {
            BrowserSession s = new BrowserSession(port);
            assertThat(s.login(organizer.email(), PurchaseFixtures.PASSWORD).status()).isEqualTo(200);
            return s;
        }).toList();
        int occupied = f.occupied(event);
        var run = ConcurrentExecution.run(n, ROUND_TIMEOUT, i -> () -> checkIn(sessions.get(i), ticket[1]));
        Map<String, Long> byMessage = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
        log.info("conc.checkin n={} ticketId={} result={} elapsedMs={} startSkewUs={}", n, ticket[0], byMessage,
                run.elapsed().toMillis(), run.maxStartSkewNanos() / 1_000);
        assertThat(run.errors()).isEmpty();
        Map<String, Object> after = row(ticket[0]);
        assertThat(after.get("checked_in")).isEqualTo(true);
        assertThat(after.get("status")).isEqualTo("confirmed");
        assertThat(after.get("price_cents")).isEqualTo(10_000L);
        assertThat(f.occupied(event)).as("ocupação inalterada").isEqualTo(occupied);
        return byMessage;
    }

    @Test
    @DisplayName("[TS-F05-003][CT-F05-008] 2 check-ins simultâneos do mesmo ingresso real: 1 \"Entrada liberada\" e 1 \"Ingresso já utilizado\"")
    void twoSimultaneous() throws Exception {
        assertThat(round(2, confirmedTicket())).containsExactlyInAnyOrderEntriesOf(
                Map.of("Entrada liberada", 1L, "Ingresso já utilizado", 1L));
    }

    @Test
    @DisplayName("[TS-F05-003][CT-F05-008][CONC-05][XAC-F03-F05-005] 10 check-ins simultâneos em 5 ingressos reais: em cada um 1 liberada e 9 já utilizado")
    void tenSimultaneousFiveTickets() throws Exception {
        for (int i = 1; i <= 5; i++) {
            assertThat(round(10, confirmedTicket())).as("ingresso %d", i).containsExactlyInAnyOrderEntriesOf(
                    Map.of("Entrada liberada", 1L, "Ingresso já utilizado", 9L));
        }
    }

    @Test
    @DisplayName("[TS-F05-003][CONC-05][XAC-FND-F05-001] 20 check-ins simultâneos (N do plano): 1 liberada e 19 já utilizado")
    void twentySimultaneous() throws Exception {
        assertThat(round(20, confirmedTicket())).containsExactlyInAnyOrderEntriesOf(
                Map.of("Entrada liberada", 1L, "Ingresso já utilizado", 19L));
    }

    @Test
    @DisplayName("[TS-F05-003][etapa 8.32] confirmação de pagamento concorrente com 10 check-ins: o resultado é uma ordem serial válida")
    void paymentConfirmationRacesWithCheckIns() throws Exception {
        for (int round = 1; round <= 5; round++) {
            List<BrowserSession> sessions = java.util.stream.IntStream.range(0, 10).mapToObj(i -> {
                BrowserSession s = new BrowserSession(port);
                s.login(organizer.email(), PurchaseFixtures.PASSWORD);
                return s;
            }).toList();
            // Ingresso pending criado pelo núcleo compartilhado (mesma transação da compra: lock X +
            // createPending), sem job agendado: só a tarefa 0 abaixo o confirma.
            TicketView pending = tx.execute(s -> {
                locks.lockForUpdate(event);
                return lifecycle.createPending(new NewTicket(event, Channel.STOREFRONT, participant.id(), null, null,
                        10_000));
            });
            UUID ticketId = pending.id();
            String code = pending.code();
            assertThat(checkIn(sessions.getFirst(), code)).isEqualTo("Ingresso não confirmado");
            // Tarefa 0 confirma o pagamento pelas primitivas do worker (lock S + pending->confirmed);
            // as outras 10 tentam o check-in ao mesmo tempo.
            var run = ConcurrentExecution.run(11, ROUND_TIMEOUT, i -> () -> i == 0
                    ? (tx.execute(s -> {
                        locks.lockForShare(event);
                        return lifecycle.confirm(ticketId);
                    }) ? "confirmado" : "nao confirmado")
                    : checkIn(sessions.get(i - 1), code));
            Map<String, Long> byMessage = run.countBy(o -> o.failed() ? "erro: " + o.error() : o.value());
            log.info("conc.checkin.payment round={} result={}", round, byMessage);
            assertThat(run.errors()).isEmpty();
            assertThat(byMessage).containsEntry("confirmado", 1L);
            long allowed = byMessage.getOrDefault("Entrada liberada", 0L);
            long used = byMessage.getOrDefault("Ingresso já utilizado", 0L);
            long notConfirmed = byMessage.getOrDefault("Ingresso não confirmado", 0L);
            assertThat(allowed + used + notConfirmed).as("só saídas válidas").isEqualTo(10);
            assertThat(allowed).as("no máximo uma entrada").isLessThanOrEqualTo(1);
            assertThat(used).as("\"já utilizado\" só existe depois de uma liberada").isLessThanOrEqualTo(allowed * 9);
            Map<String, Object> after = row(ticketId.toString());
            assertThat(after.get("status")).isEqualTo("confirmed");
            assertThat(after.get("checked_in")).isEqualTo(allowed == 1);
            // Ordem serial: as não confirmadas aconteceram antes da confirmação; depois dela, um novo
            // check-in decide normalmente.
            String next = checkIn(sessions.getFirst(), code);
            assertThat(next).isEqualTo(allowed == 1 ? "Ingresso já utilizado" : "Entrada liberada");
        }
    }
}
