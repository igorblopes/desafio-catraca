package br.com.catraca.checkin.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.checkin.api.CheckInOutcome;
import br.com.catraca.checkin.api.CheckInResult;
import br.com.catraca.checkin.api.CheckInService;
import br.com.catraca.events.api.EventCancellation;
import br.com.catraca.events.api.EventLocks;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.tickets.api.CancelCounts;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketView;

/**
 * Serviço de check-in contra PostgreSQL real (TS-F05-002; AC-F05-001..008, 012; CP-F05-02).
 * Ingressos e eventos por fixture SQL; a precedência com ingressos reais da vitrine e o HTTP ficam
 * em {@code CheckInHttpIT}, a concorrência em {@code CheckInConcurrencyIT}.
 */
@IntegrationTest
class CheckInServiceIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private CheckInService service;
    @Autowired
    private EventLocks locks;
    @Autowired
    private EventCancellation cancellation;
    @Autowired
    private TicketLifecycle lifecycle;
    @Autowired
    private TicketQueries queries;
    @Autowired
    private PlatformTransactionManager transactions;
    @Autowired
    private TransactionTemplate tx;

    private Fixtures fixtures;
    private UUID organizer;
    private UUID event;

    @BeforeEach
    void setUp() {
        fixtures = new Fixtures(jdbc);
        organizer = fixtures.user("organizer");
        event = fixtures.event(organizer, "published", 10, 12_345);
    }

    private Actor owner() {
        return new Actor(organizer, Role.ORGANIZER);
    }

    /**
     * Ingresso por fixture com o código em maiúsculas, como os gerados pela F03 (Crockford): o
     * check-in normaliza o código digitado para maiúsculas, e o {@code Fixtures} compartilhado usa
     * hexadecimal minúsculo.
     */
    private UUID ticket(UUID eventId, String status) {
        return ticket(eventId, status, fixtures.user("participant"), false);
    }

    private UUID ticket(UUID eventId, String status, UUID participant, boolean checkedIn) {
        UUID id = fixtures.ticket(eventId, status, participant, checkedIn);
        jdbc.update("update tickets set code = upper(code) where id = ?", id);
        return id;
    }

    private String code(UUID ticket) {
        return jdbc.queryForObject("select code from tickets where id = ?", String.class, ticket);
    }

    /** Tudo que o check-in não pode mudar, mais {@code checked_in}/{@code checked_in_at}. */
    private Map<String, Object> row(UUID ticket) {
        return jdbc.queryForMap("""
                select code, event_id, participant_id, partner_id, channel, price_cents, buyer_email, status,
                       status_changed_at, created_at, checked_in, checked_in_at
                  from tickets where id = ?""", ticket);
    }

    private int occupied(UUID eventId) {
        return jdbc.queryForObject("select count(*) from tickets where event_id = ? and status in ('pending','confirmed')",
                Integer.class, eventId);
    }

    private CheckInResult checkIn(UUID eventId, String code) {
        return service.checkIn(eventId, code, owner()).orElseThrow();
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-001][AC-F05-001] confirmado entra uma vez: checkedIn=true, status e demais colunas iguais; a 2a tentativa é \"Ingresso já utilizado\"")
    void confirmedEntersOnce() {
        UUID ticket = ticket(event, "confirmed");
        Map<String, Object> before = row(ticket);
        int occupiedBefore = occupied(event);

        CheckInResult first = checkIn(event, code(ticket));

        assertThat(first).isEqualTo(new CheckInResult(CheckInOutcome.ENTRY_ALLOWED, "Entrada liberada", ticket));
        Map<String, Object> after = row(ticket);
        assertThat(after.get("checked_in")).isEqualTo(true);
        assertThat(after.get("checked_in_at")).isNotNull();
        assertThat(after).as("só checked_in/checked_in_at mudam")
                .usingRecursiveComparison().ignoringFields("checked_in", "checked_in_at").isEqualTo(before);
        assertThat(occupied(event)).isEqualTo(occupiedBefore);
        assertThat(queries.findById(ticket).orElseThrow().checkedIn()).as("CAP-F05-002 via TicketQueries").isTrue();

        CheckInResult second = checkIn(event, code(ticket));
        assertThat(second.outcome()).isEqualTo(CheckInOutcome.ALREADY_USED);
        assertThat(second.message()).isEqualTo("Ingresso já utilizado");
        assertThat(row(ticket)).as("a 2a tentativa não muda nada, nem checked_in_at").isEqualTo(after);
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-002][AC-F05-002] código inexistente, também em minúsculas e com espaços")
    void unknownCode() {
        assertThat(checkIn(event, "ZZZZZZZZ").message()).isEqualTo("Ingresso inválido para este evento");
        assertThat(checkIn(event, " k7q2m9xa ").message()).isEqualTo("Ingresso inválido para este evento");
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-002] código digitado em minúsculas e com espaços localiza o ingresso")
    void normalizedCodeFindsTicket() {
        UUID ticket = ticket(event, "confirmed");
        String typed = "  " + code(ticket).toLowerCase() + " ";
        assertThat(checkIn(event, typed).outcome()).isEqualTo(CheckInOutcome.ENTRY_ALLOWED);
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-003][AC-F05-003] ingresso de outro evento do MESMO organizador é inválido e não é marcado")
    void ticketOfAnotherEventOfTheSameOrganizer() {
        UUID otherEvent = fixtures.event(organizer, "published", 10, 10_000);
        UUID ticket = ticket(otherEvent, "confirmed");
        Map<String, Object> before = row(ticket);

        CheckInResult result = checkIn(event, code(ticket));

        assertThat(result.outcome()).isEqualTo(CheckInOutcome.INVALID_FOR_EVENT);
        assertThat(result.ticketId()).as("nada sobre o ingresso alheio na resposta").isNull();
        assertThat(row(ticket)).isEqualTo(before);
        assertThat(checkIn(otherEvent, code(ticket)).outcome()).as("no próprio evento entra").isEqualTo(CheckInOutcome.ENTRY_ALLOWED);
    }

    @ParameterizedTest(name = "[TS-F05-002][CT-F05-005][CT-F05-010] ingresso {0}, checkedIn={1}: \"Ingresso não confirmado\" e nada muda")
    @CsvSource({ "pending,false", "declined,false", "cancelled,false", "refunded,false", "refunded,true", "cancelled,true" })
    void notConfirmed(String status, boolean checkedIn) {
        UUID ticket = ticket(event, status, fixtures.user("participant"), checkedIn);
        Map<String, Object> before = row(ticket);
        assertThat(checkIn(event, code(ticket)).message()).isEqualTo("Ingresso não confirmado");
        assertThat(row(ticket)).isEqualTo(before);
    }

    @ParameterizedTest(name = "[TS-F05-002][CT-F05-004][CT-F05-007] evento cancelado (fixture), ingresso {0}, checkedIn={1}: \"Evento cancelado\"")
    @CsvSource({ "refunded,false", "refunded,true", "cancelled,false", "declined,false", "confirmed,false", "pending,false" })
    void cancelledEvent(String status, boolean checkedIn) {
        // Fixture de evento cancelado (contrato CT-F05-004/007): o cancelamento real é da F06. A
        // combinação confirmed/pending em evento cancelado não existe com F06, mas a regra 2 vem
        // antes do status e é exercitada isoladamente.
        UUID cancelled = fixtures.event(organizer, "cancelled", 10, 10_000);
        UUID ticket = ticket(cancelled, status, fixtures.user("participant"), checkedIn);
        Map<String, Object> before = row(ticket);
        assertThat(checkIn(cancelled, code(ticket)).message()).isEqualTo("Evento cancelado");
        assertThat(row(ticket)).isEqualTo(before);
    }

    @Test
    @DisplayName("[TS-F05-002][CT-F05-007] evento cancelado: código inexistente ou de outro evento ainda é \"Ingresso inválido para este evento\"")
    void cancelledEventStillChecksMembershipFirst() {
        UUID cancelled = fixtures.event(organizer, "cancelled", 10, 10_000);
        UUID foreign = ticket(event, "confirmed", fixtures.user("participant"), true);
        assertThat(checkIn(cancelled, "ZZZZZZZZ").outcome()).isEqualTo(CheckInOutcome.INVALID_FOR_EVENT);
        assertThat(checkIn(cancelled, code(foreign)).outcome()).isEqualTo(CheckInOutcome.INVALID_FOR_EVENT);
    }

    @Test
    @DisplayName("[TS-F05-002][INV-013] ingresso do canal partner (fixture) segue exatamente o mesmo fluxo")
    void partnerChannelTicket() {
        UUID partner = fixtures.partner();
        TicketView created = tx.execute(s -> lifecycle.createPending(
                new NewTicket(event, Channel.PARTNER, null, partner, "ana@example.com", 12_345)));
        assertThat(checkIn(event, created.code()).outcome()).isEqualTo(CheckInOutcome.NOT_CONFIRMED);
        tx.executeWithoutResult(s -> {
            locks.lockForShare(event);
            lifecycle.confirm(created.id());
        });
        assertThat(checkIn(event, created.code()).outcome()).isEqualTo(CheckInOutcome.ENTRY_ALLOWED);
        assertThat(checkIn(event, created.code()).outcome()).isEqualTo(CheckInOutcome.ALREADY_USED);
        TicketView after = queries.findById(created.id()).orElseThrow();
        assertThat(after.status().value()).isEqualTo("confirmed");
        assertThat(after.checkedIn()).isTrue();
        assertThat(after.priceCents()).isEqualTo(12_345);
    }

    @Test
    @DisplayName("[TS-F05-004][CT-F05-009][AC-F05-010] evento de outro organizador ou inexistente: vazio (404) antes da precedência, nada muda")
    void foreignOrMissingEventIsEmpty() {
        UUID ticket = ticket(event, "confirmed");
        Map<String, Object> before = row(ticket);
        Actor other = new Actor(fixtures.user("organizer"), Role.ORGANIZER);
        assertThat(service.checkIn(event, code(ticket), other)).isEmpty();
        assertThat(service.checkIn(event, "ZZZZZZZZ", other)).as("mesma resposta com código inexistente").isEmpty();
        assertThat(service.checkIn(UUID.randomUUID(), code(ticket), owner())).isEmpty();
        assertThat(row(ticket)).isEqualTo(before);
    }

    @Test
    @DisplayName("[TS-F05-004][AC-F05-011] participante não executa check-in nem com o id de um organizador")
    void participantIsDenied() {
        UUID ticket = ticket(event, "confirmed");
        assertThatThrownBy(() -> service.checkIn(event, code(ticket), new Actor(organizer, Role.PARTICIPANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(row(ticket).get("checked_in")).isEqualTo(false);
    }

    @Test
    @DisplayName("[TS-F05-002] código vazio ou maior que 32 é recusado sem tocar o banco")
    void invalidCode() {
        assertThatThrownBy(() -> service.checkIn(event, "  ", owner())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.checkIn(event, "A".repeat(33), owner())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.checkIn(event, null, owner())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[TS-F05-002] não roda dentro de outra transação (sucesso só depois do próprio commit)")
    void refusesOuterTransaction() {
        UUID ticket = ticket(event, "confirmed");
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> service.checkIn(event, code(ticket), owner())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(row(ticket).get("checked_in")).isEqualTo(false);
    }

    @Test
    @DisplayName("[TS-F05-002][AC-F05-012] falha depois do UPDATE: rollback, nenhuma entrada liberada nem registrada")
    void rollbackOnFailureAfterTheUpdate() {
        UUID ticket = ticket(event, "confirmed");
        TicketLifecycle failing = new FailingAfterCheckIn(lifecycle);
        var broken = new TransactionalCheckInService(locks, queries, failing, transactions);
        assertThatThrownBy(() -> broken.checkIn(event, code(ticket), owner())).hasMessageContaining("falha simulada");
        assertThat(row(ticket).get("checked_in")).isEqualTo(false);
        assertThat(row(ticket).get("checked_in_at")).isNull();
        assertThat(checkIn(event, code(ticket)).outcome()).as("depois do rollback ainda entra uma vez").isEqualTo(CheckInOutcome.ENTRY_ALLOWED);
    }

    @Test
    @DisplayName("[TS-F05-002] UPDATE com 0 linhas: relê e reaplica a precedência (aqui: outro check-in venceu)")
    void zeroRowsRereadsAndReappliesPrecedence() {
        UUID ticket = ticket(event, "confirmed");
        // Simula a corrida de forma determinística: entre a leitura do serviço e o UPDATE, outra
        // transação commitou o check-in. O markCheckedIn real então afeta 0 linhas.
        TicketLifecycle racing = new RacingCheckIn(lifecycle, () -> jdbc.update(
                "update tickets set checked_in = true, checked_in_at = now() where id = ?", ticket));
        var raced = new TransactionalCheckInService(locks, queries, racing, transactions);
        CheckInResult result = raced.checkIn(event, code(ticket), owner()).orElseThrow();
        assertThat(result.outcome()).isEqualTo(CheckInOutcome.ALREADY_USED);
    }

    @Test
    @DisplayName("[XAC-F05-F06-001 preparação][RISK-005] cancelamento em curso: o check-in espera o commit e responde \"Evento cancelado\"")
    void waitsForCancellationInProgress() throws Exception {
        UUID ticket = ticket(event, "confirmed");
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            // Protocolo do cancelamento (F06, ADR-007) reproduzido só com as primitivas da FND:
            // lock X do evento -> markCancelled -> cancelAllForEvent, numa transação.
            Future<CancelCounts> cancel = pool.submit(() -> tx.execute(s -> {
                locks.lockForUpdate(event);
                locked.countDown();
                await(release);
                cancellation.markCancelled(event);
                return lifecycle.cancelAllForEvent(event);
            }));
            assertThat(locked.await(5, TimeUnit.SECONDS)).isTrue();
            Future<Optional<CheckInResult>> checkIn = pool.submit(() -> service.checkIn(event, code(ticket), owner()));
            Thread.sleep(300);
            assertThat(checkIn.isDone()).as("check-in bloqueado pelo lock X do cancelamento").isFalse();
            release.countDown();
            assertThat(cancel.get(10, TimeUnit.SECONDS)).isEqualTo(new CancelCounts(0, 1));
            assertThat(checkIn.get(10, TimeUnit.SECONDS).orElseThrow().message()).isEqualTo("Evento cancelado");
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        Map<String, Object> after = row(ticket);
        assertThat(after.get("status")).isEqualTo("refunded");
        assertThat(after.get("checked_in")).isEqualTo(false);
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch não liberado");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** Delegação de {@link TicketLifecycle} que falha logo depois de marcar o check-in. */
    private record FailingAfterCheckIn(TicketLifecycle real) implements TicketLifecycle {
        @Override
        public TicketView createPending(NewTicket ticket) {
            return real.createPending(ticket);
        }

        @Override
        public boolean confirm(UUID ticketId) {
            return real.confirm(ticketId);
        }

        @Override
        public boolean decline(UUID ticketId) {
            return real.decline(ticketId);
        }

        @Override
        public CancelCounts cancelAllForEvent(UUID eventId) {
            return real.cancelAllForEvent(eventId);
        }

        @Override
        public boolean markCheckedIn(UUID ticketId) {
            boolean marked = real.markCheckedIn(ticketId);
            assertThat(marked).isTrue();
            throw new IllegalStateException("falha simulada depois do UPDATE");
        }
    }

    /** Delegação que, antes do UPDATE real, deixa outra conexão commitar uma mudança no ingresso. */
    private record RacingCheckIn(TicketLifecycle real, Runnable concurrentCommit) implements TicketLifecycle {
        @Override
        public TicketView createPending(NewTicket ticket) {
            return real.createPending(ticket);
        }

        @Override
        public boolean confirm(UUID ticketId) {
            return real.confirm(ticketId);
        }

        @Override
        public boolean decline(UUID ticketId) {
            return real.decline(ticketId);
        }

        @Override
        public CancelCounts cancelAllForEvent(UUID eventId) {
            return real.cancelAllForEvent(eventId);
        }

        @Override
        public boolean markCheckedIn(UUID ticketId) {
            Thread other = new Thread(concurrentCommit);
            other.start();
            try {
                other.join(10_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
            return real.markCheckedIn(ticketId);
        }
    }
}
