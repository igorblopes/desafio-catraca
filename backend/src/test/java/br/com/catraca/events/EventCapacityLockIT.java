package br.com.catraca.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * A edição de lotação segue o protocolo P2 da FND (T-08): espera o lock exclusivo do evento e só
 * então conta as ocupadas. Simula uma "compra" que segura o lock enquanto grava ingressos por
 * fixture; sem o lock a edição contaria 0 ocupadas e aceitaria a lotação 2.
 *
 * <p><strong>Não é a prova de ausência de overselling</strong> (R07/INV-001 com compras reais):
 * essa é XAC-F02-F03-007 / CT-F03-021, no contrato da F03.
 */
@IntegrationTest
class EventCapacityLockIT {

    private static final String PASSWORD = "senha-de-teste-1";

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate tx;
    @Autowired
    private EventLocks locks;
    @Autowired
    private PasswordEncoder passwords;

    @Test
    @DisplayName("[TS-F02-004][T-08] edição de lotação espera o lock do evento e conta as ocupadas depois dele")
    void capacityEditWaitsForEventLock() throws Exception {
        UUID organizer = UUID.randomUUID();
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, 'Lock', 'organizer')",
                organizer, organizer + "@lock.test", passwords.encode(PASSWORD));
        Fixtures fixtures = new Fixtures(jdbc);
        UUID event = fixtures.event(organizer, "published", 5, 10_000);
        BrowserSession session = new BrowserSession(port);
        assertThat(session.login(organizer + "@lock.test", PASSWORD).status()).isEqualTo(200);

        CountDownLatch locked = new CountDownLatch(1);
        CompletableFuture<Void> holder = CompletableFuture.runAsync(() -> tx.executeWithoutResult(status -> {
            assertThat(locks.lockForUpdate(event)).isPresent();
            fixtures.ticket(event, "pending");
            fixtures.ticket(event, "pending");
            fixtures.ticket(event, "confirmed");
            locked.countDown();
            sleep(Duration.ofMillis(1500));
        }));
        assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

        long start = System.nanoTime();
        String startsAt = Instant.now().plus(30, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS).toString();
        Response response = session.put("/api/organizer/events/" + event, "{\"name\":\"Evento\",\"startsAt\":\""
                + startsAt + "\",\"venue\":\"Local\",\"capacity\":2,\"priceCents\":10000}");
        Duration waited = Duration.ofNanos(System.nanoTime() - start);
        holder.get(10, TimeUnit.SECONDS);

        assertThat(response.status()).as(response.body()).isEqualTo(409);
        assertThat(response.field("error")).isEqualTo("capacity_below_occupied");
        assertThat(waited).as("a edição esperou o commit de quem segurava o lock").isGreaterThan(Duration.ofMillis(1000));
        assertThat(jdbc.queryForObject("select capacity from events where id = ?", Integer.class, event)).isEqualTo(5);
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
