package br.com.catraca.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.events.api.EventCancellation;
import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.events.api.EventStatus;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

@IntegrationTest
class EventLocksIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate tx;
    @Autowired
    private EventLocks locks;
    @Autowired
    private EventCancellation cancellation;

    private Fixtures fixtures;
    private UUID organizer;
    private UUID event;

    @BeforeEach
    void setUp() {
        fixtures = new Fixtures(jdbc);
        organizer = fixtures.user("organizer");
        event = fixtures.event(organizer, "published", 5, 10_000);
    }

    @Test
    @DisplayName("[TS-FND-003][CT-FND-003] sem transação, todo lock é IllegalStateException")
    void requiresTransaction() {
        assertThatThrownBy(() -> locks.lockForUpdate(event)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> locks.lockForShare(event)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> locks.lockOwnedForUpdate(event, organizer)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> locks.lockOwnedForShare(event, organizer)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cancellation.markCancelled(event)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("[CT-FND-014] snapshot lido sob lock; ausente ou de outro dono devolve vazio")
    void snapshotAndOwnership() {
        EventSnapshot snapshot = tx.execute(s -> locks.lockForUpdate(event)).orElseThrow();
        assertThat(snapshot.organizerId()).isEqualTo(organizer);
        assertThat(snapshot.status()).isEqualTo(EventStatus.PUBLISHED);
        assertThat(snapshot.capacity()).isEqualTo(5);
        assertThat(snapshot.priceCents()).isEqualTo(10_000);
        assertThat(snapshot.startsAt()).isNotNull();
        assertThat(tx.<Optional<EventSnapshot>>execute(s -> locks.lockForShare(UUID.randomUUID()))).isEmpty();
        assertThat(tx.<Optional<EventSnapshot>>execute(s -> locks.lockOwnedForUpdate(event, organizer))).isPresent();
        assertThat(tx.<Optional<EventSnapshot>>execute(s -> locks.lockOwnedForUpdate(event, UUID.randomUUID()))).isEmpty();
        assertThat(tx.<Optional<EventSnapshot>>execute(s -> locks.lockOwnedForShare(event, organizer))).isPresent();
        assertThat(tx.<Optional<EventSnapshot>>execute(s -> locks.lockOwnedForShare(event, UUID.randomUUID()))).isEmpty();
    }

    @Test
    @DisplayName("[CT-FND-003] a transação com lock usa READ COMMITTED e lock_timeout de 5 s")
    void isolationAndLockTimeout() {
        tx.executeWithoutResult(s -> {
            locks.lockForUpdate(event);
            assertThat(jdbc.queryForObject("show transaction_isolation", String.class)).isEqualTo("read committed");
            assertThat(jdbc.queryForObject("show lock_timeout", String.class)).isEqualTo("5s");
        });
        assertThat(jdbc.queryForObject("show lock_timeout", String.class)).isNotEqualTo("5s");
    }

    @Test
    @DisplayName("[TS-FND-004][CT-FND-003] a segunda transação espera o commit e enxerga o que foi gravado")
    void exclusiveLockSerializes() throws Exception {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        var first = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            locks.lockForUpdate(event);
            jdbc.update("update events set capacity = 7 where id = ?", event);
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(5, TimeUnit.SECONDS)).isTrue();
        var second = lockInBackground(locks::lockForUpdate);
        assertThatThrownBy(() -> second.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        release.countDown();
        first.get(5, TimeUnit.SECONDS);
        assertThat(second.get(5, TimeUnit.SECONDS).orElseThrow().capacity()).isEqualTo(7);
    }

    @Test
    @DisplayName("[TS-FND-004] locks compartilhados convivem e bloqueiam o exclusivo (P3)")
    void sharedLocks() throws Exception {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        var first = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            locks.lockForShare(event);
            holding.countDown();
            await(release);
        }));
        assertThat(holding.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(lockInBackground(locks::lockForShare).get(3, TimeUnit.SECONDS)).isPresent();
        var exclusive = lockInBackground(locks::lockForUpdate);
        assertThatThrownBy(() -> exclusive.get(700, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        release.countDown();
        first.get(5, TimeUnit.SECONDS);
        assertThat(exclusive.get(5, TimeUnit.SECONDS)).isPresent();
    }

    @Test
    @DisplayName("[TS-FND-004] espera acima de 5 s vira erro técnico, nunca resultado de negócio")
    void lockTimeout() throws Exception {
        CountDownLatch holding = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        var first = CompletableFuture.runAsync(() -> tx.executeWithoutResult(s -> {
            locks.lockForUpdate(event);
            holding.countDown();
            await(release);
        }));
        try {
            assertThat(holding.await(5, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> tx.execute(s -> locks.lockForUpdate(event)))
                    .isInstanceOf(PessimisticLockingFailureException.class);
        } finally {
            release.countDown();
            first.get(5, TimeUnit.SECONDS);
        }
    }

    @Test
    @DisplayName("[TS-FND-002] cancelamento do evento só sai de published")
    void eventCancellationIsConditional() {
        assertThat(cancel(fixtures.event(organizer, "draft", 5, 100))).isFalse();
        assertThat(cancel(event)).isTrue();
        assertThat(cancel(event)).isFalse();
        assertThat(jdbc.queryForObject("select status from events where id = ?", String.class, event))
                .isEqualTo("cancelled");
    }

    private boolean cancel(UUID eventId) {
        return tx.execute(s -> {
            locks.lockForUpdate(eventId);
            return cancellation.markCancelled(eventId);
        });
    }

    private CompletableFuture<Optional<EventSnapshot>> lockInBackground(
            Function<UUID, Optional<EventSnapshot>> lock) {
        return CompletableFuture.supplyAsync(() -> tx.execute(s -> lock.apply(event)));
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch não liberado");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
