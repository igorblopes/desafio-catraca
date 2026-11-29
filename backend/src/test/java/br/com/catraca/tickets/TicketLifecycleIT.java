package br.com.catraca.tickets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.events.api.spi.OccupancyQuery;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.tickets.api.CancelCounts;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.NewTicket;
import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;
import br.com.catraca.tickets.application.TicketLifecycleService;
import br.com.catraca.tickets.persistence.TicketWriteRepository;

/** Primitivas de ingresso contra PostgreSQL real (FND spec §14, B-FND-02..06). */
@IntegrationTest
class TicketLifecycleIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private TransactionTemplate tx;
    @Autowired
    private TicketLifecycle lifecycle;
    @Autowired
    private TicketQueries queries;
    @Autowired
    private OccupancyQuery occupancy;
    @Autowired
    private TicketWriteRepository writes;

    private Fixtures fixtures;
    private UUID event;

    @BeforeEach
    void setUp() {
        fixtures = new Fixtures(jdbc);
        event = fixtures.publishedEvent();
    }

    /** 20 células: estado inicial, gatilho, linhas afetadas, status final. */
    static Stream<Arguments> matrix() {
        return Stream.of(
                Arguments.of("pending", "approval", 1, "confirmed"),
                Arguments.of("pending", "decline", 1, "declined"),
                Arguments.of("pending", "cancellation", 1, "cancelled"),
                Arguments.of("pending", "check-in", 0, "pending"),
                Arguments.of("confirmed", "approval", 0, "confirmed"),
                Arguments.of("confirmed", "decline", 0, "confirmed"),
                Arguments.of("confirmed", "cancellation", 1, "refunded"),
                Arguments.of("confirmed", "check-in", 1, "confirmed"),
                Arguments.of("declined", "approval", 0, "declined"),
                Arguments.of("declined", "decline", 0, "declined"),
                Arguments.of("declined", "cancellation", 0, "declined"),
                Arguments.of("declined", "check-in", 0, "declined"),
                Arguments.of("cancelled", "approval", 0, "cancelled"),
                Arguments.of("cancelled", "decline", 0, "cancelled"),
                Arguments.of("cancelled", "cancellation", 0, "cancelled"),
                Arguments.of("cancelled", "check-in", 0, "cancelled"),
                Arguments.of("refunded", "approval", 0, "refunded"),
                Arguments.of("refunded", "decline", 0, "refunded"),
                Arguments.of("refunded", "cancellation", 0, "refunded"),
                Arguments.of("refunded", "check-in", 0, "refunded"));
    }

    @ParameterizedTest(name = "[TS-FND-002][CT-FND-002] {0} x {1}: {2} linha(s), fica {3}")
    @MethodSource("matrix")
    void transitionMatrix(String from, String trigger, int rows, String finalStatus) {
        UUID ticket = fixtures.ticket(event, from);
        int affected = tx.execute(status -> switch (trigger) {
            case "approval" -> lifecycle.confirm(ticket) ? 1 : 0;
            case "decline" -> lifecycle.decline(ticket) ? 1 : 0;
            case "check-in" -> lifecycle.markCheckedIn(ticket) ? 1 : 0;
            default -> {
                CancelCounts counts = lifecycle.cancelAllForEvent(event);
                yield counts.pendingCancelled() + counts.confirmedRefunded();
            }
        });
        TicketView view = queries.findById(ticket).orElseThrow();
        assertThat(affected).isEqualTo(rows);
        assertThat(view.status().value()).isEqualTo(finalStatus);
        assertThat(view.checkedIn()).isEqualTo(trigger.equals("check-in") && rows == 1);
    }

    @Test
    @DisplayName("[TS-FND-002] check-in só uma vez")
    void checkInOnce() {
        UUID ticket = fixtures.ticket(event, "confirmed");
        assertThat(tx.<Boolean>execute(s -> lifecycle.markCheckedIn(ticket))).isTrue();
        assertThat(tx.<Boolean>execute(s -> lifecycle.markCheckedIn(ticket))).isFalse();
    }

    @Test
    @DisplayName("[CT-FND-014] cancelamento em lote devolve as contagens e preserva recusados")
    void cancelAll() {
        UUID declined = fixtures.ticket(event, "declined");
        fixtures.ticket(event, "pending");
        fixtures.ticket(event, "pending");
        fixtures.ticket(event, "confirmed");
        UUID other = fixtures.ticket(fixtures.publishedEvent(), "confirmed");
        CancelCounts counts = tx.execute(s -> lifecycle.cancelAllForEvent(event));
        assertThat(counts).isEqualTo(new CancelCounts(2, 1));
        assertThat(queries.findById(declined).orElseThrow().status()).isEqualTo(TicketStatus.DECLINED);
        assertThat(queries.findById(other).orElseThrow().status()).isEqualTo(TicketStatus.CONFIRMED);
    }

    @Test
    @DisplayName("[TS-FND-005][CT-FND-004] ocupação conta só pending e confirmed")
    void occupancyCountsPendingAndConfirmed() {
        for (String status : List.of("pending", "confirmed", "declined", "cancelled", "refunded")) {
            fixtures.ticket(event, status);
        }
        assertThat(occupancy.countOccupied(event)).isEqualTo(2);
        assertThat(occupancy.countOccupied(UUID.randomUUID())).isZero();
    }

    @Test
    @DisplayName("[CT-FND-014] cria pendente nos dois canais com código único e preço informado")
    void createsPending() {
        UUID participant = fixtures.user("participant");
        UUID partner = fixtures.partner();
        TicketView storefront = tx.execute(s -> lifecycle.createPending(
                new NewTicket(event, Channel.STOREFRONT, participant, null, null, 10_000)));
        TicketView api = tx.execute(s -> lifecycle.createPending(
                new NewTicket(event, Channel.PARTNER, null, partner, "ana@example.com", 15_000)));
        assertThat(storefront.status()).isEqualTo(TicketStatus.PENDING);
        assertThat(storefront.checkedIn()).isFalse();
        assertThat(api.priceCents()).isEqualTo(15_000);
        assertThat(api.participantId()).isNull();
        assertThat(api.code()).hasSize(8).isNotEqualTo(storefront.code());
        assertThat(queries.findByCode(api.code())).contains(api);
        assertThat(queries.findById(storefront.id())).contains(storefront);
        assertThat(queries.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    @DisplayName("[CT-FND-014] lista do participante: só os dele, do mais novo ao mais antigo")
    void listByParticipant() {
        UUID participant = fixtures.user("participant");
        UUID older = fixtures.ticket(event, "confirmed", participant, false);
        UUID newer = fixtures.ticket(event, "pending", participant, false);
        jdbc.update("update tickets set created_at = now() - interval '1 hour' where id = ?", older);
        fixtures.ticket(event, "pending");
        assertThat(queries.listByParticipant(participant)).extracting(TicketView::id).containsExactly(newer, older);
    }

    @Test
    @DisplayName("[TS-FND-002] colisão de código repete só o INSERT, na mesma transação")
    void codeCollisionRetries() {
        UUID participant = fixtures.user("participant");
        String taken = UUID.randomUUID().toString().substring(0, 8);
        String free = UUID.randomUUID().toString().substring(0, 8);
        var codes = new ArrayDeque<>(List.of(taken, taken, free));
        var service = new TicketLifecycleService(writes, codes::pop);
        var ticket = new NewTicket(event, Channel.STOREFRONT, participant, null, null, 10_000);
        List<TicketView> created = tx.execute(s -> List.of(service.createPending(ticket), service.createPending(ticket)));
        assertThat(created).extracting(TicketView::code).containsExactly(taken, free);
    }

    @Test
    @DisplayName("[TS-FND-002] depois de 5 colisões é erro técnico e nada é gravado")
    void codeCollisionGivesUp() {
        UUID participant = fixtures.user("participant");
        String taken = UUID.randomUUID().toString().substring(0, 8);
        var service = new TicketLifecycleService(writes, () -> taken);
        var ticket = new NewTicket(event, Channel.STOREFRONT, participant, null, null, 10_000);
        tx.executeWithoutResult(s -> service.createPending(ticket));
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> service.createPending(ticket)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(occupancy.countOccupied(event)).isEqualTo(1);
    }

    @Test
    @DisplayName("[CT-FND-014] toda escrita exige a transação do chamador")
    void writesRequireTransaction() {
        UUID ticket = fixtures.ticket(event, "pending");
        Map<String, Runnable> calls = Map.of(
                "createPending", () -> lifecycle.createPending(
                        new NewTicket(event, Channel.STOREFRONT, fixtures.user("participant"), null, null, 1)),
                "confirm", () -> lifecycle.confirm(ticket),
                "decline", () -> lifecycle.decline(ticket),
                "cancelAllForEvent", () -> lifecycle.cancelAllForEvent(event),
                "markCheckedIn", () -> lifecycle.markCheckedIn(ticket));
        calls.forEach((name, call) -> assertThatThrownBy(call::run).as(name)
                .isInstanceOf(IllegalStateException.class));
        assertThat(queries.findById(ticket).orElseThrow().status()).isEqualTo(TicketStatus.PENDING);
    }
}
