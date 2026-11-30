package br.com.catraca.cancellation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.cancellation.api.CancellationResult;
import br.com.catraca.cancellation.api.CancellationResult.Cancelled;
import br.com.catraca.cancellation.api.CancellationResult.NotCancellable;
import br.com.catraca.cancellation.api.EventCancellationService;
import br.com.catraca.events.api.EventStatus;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;

/**
 * Serviço de cancelamento contra PostgreSQL real, com ingressos por fixture SQL (TASK-F06-002,
 * TASK-F06-003; TS-F06-001, TS-F06-003; CP-F06-01). Ingressos reais, HTTP e efeitos nas outras
 * features ficam em {@code CancellationHttpIT}; concorrência em {@code CancellationConcurrencyIT}.
 * Validações do implementador; a avaliação independente executa o contrato em outra sessão.
 */
@IntegrationTest
class EventCancellationServiceIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EventCancellationService service;
    @Autowired
    private PlatformTransactionManager transactions;

    private Fixtures fx;
    private UUID organizer;
    private Actor actor;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(jdbc);
        organizer = fx.user("organizer");
        actor = new Actor(organizer, Role.ORGANIZER);
    }

    private UUID published() {
        return fx.event(organizer, "published", 200, 10_000);
    }

    private Map<String, Long> statusCounts(UUID event) {
        return jdbc.queryForList("select status, count(*) as n from tickets where event_id = ? group by status", event)
                .stream().collect(Collectors.toMap(r -> (String) r.get("status"), r -> (Long) r.get("n")));
    }

    private Map<String, Object> eventRow(UUID event) {
        return jdbc.queryForMap("select name, venue, starts_at, capacity, price_cents, status, cancelled_at from events where id = ?", event);
    }

    private List<Map<String, Object>> ticketRows(UUID event) {
        return jdbc.queryForList("""
                select id, code, event_id, participant_id, channel, price_cents, checked_in, checked_in_at
                  from tickets where event_id = ? order by id""", event);
    }

    @Test
    @DisplayName("[TS-F06-001][CT-F06-001][AC-F06-001] evento publicado sem ingressos: Cancelled(0,0), status cancelled e cancelled_at preenchido")
    void cancelsPublishedEventWithoutTickets() {
        UUID event = published();
        assertThat(service.cancel(event, actor)).contains(new Cancelled(0, 0));
        Map<String, Object> row = eventRow(event);
        assertThat(row.get("status")).isEqualTo("cancelled");
        assertThat(row.get("cancelled_at")).isNotNull();
    }

    @Test
    @DisplayName("[TS-F06-001][CT-F06-003][AC-F06-003..005] 3 confirmed, 2 pending, 2 declined, 1 cancelled e 1 refunded: só pending e confirmed mudam, no mesmo commit do evento")
    void ticketsFollowTheirStatusAtTheCommit() {
        UUID event = published();
        for (int i = 0; i < 3; i++) fx.ticket(event, "confirmed");
        for (int i = 0; i < 2; i++) fx.ticket(event, "pending");
        for (int i = 0; i < 2; i++) fx.ticket(event, "declined");
        fx.ticket(event, "cancelled");
        fx.ticket(event, "refunded");
        List<Map<String, Object>> before = ticketRows(event);

        assertThat(service.cancel(event, actor)).contains(new Cancelled(2, 3));

        assertThat(statusCounts(event)).containsExactlyInAnyOrderEntriesOf(
                Map.of("refunded", 4L, "cancelled", 3L, "declined", 2L));
        assertThat(ticketRows(event)).as("código, preço, canal, comprador e check-in preservados").isEqualTo(before);
    }

    @Test
    @DisplayName("[TS-F06-001][CT-F06-008][AC-F06-010] confirmed com check-in também é estornado e mantém checked_in=true (OPEN-P-12)")
    void usedTicketIsRefundedAndKeepsCheckIn() {
        UUID event = published();
        UUID used = fx.ticket(event, "confirmed", fx.user("participant"), true);
        assertThat(service.cancel(event, actor)).contains(new Cancelled(0, 1));
        Map<String, Object> row = jdbc.queryForMap("select status, checked_in, checked_in_at from tickets where id = ?", used);
        assertThat(row.get("status")).isEqualTo("refunded");
        assertThat(row.get("checked_in")).isEqualTo(true);
        assertThat(row.get("checked_in_at")).isNotNull();
        Integer checkIns = jdbc.queryForObject(
                "select count(*) from tickets where event_id = ? and status = 'confirmed' and checked_in", Integer.class, event);
        assertThat(checkIns).as("indicador futuro de check-ins (F07) não conta estornado").isZero();
    }

    @Test
    @DisplayName("[CT-F06-002][CT-F06-007][AC-F06-002][AC-F06-009] repetição e rascunho: NotCancellable, nada muda")
    void repeatAndDraftAreNotCancellable() {
        UUID event = published();
        fx.ticket(event, "confirmed");
        fx.ticket(event, "pending");
        assertThat(service.cancel(event, actor)).contains(new Cancelled(1, 1));
        Map<String, Object> eventAfter = eventRow(event);
        Map<String, Long> ticketsAfter = statusCounts(event);

        Optional<CancellationResult> again = service.cancel(event, actor);
        assertThat(again).contains(new NotCancellable(EventStatus.CANCELLED));
        assertThat(eventRow(event)).as("cancelled_at não é regravado").isEqualTo(eventAfter);
        assertThat(statusCounts(event)).isEqualTo(ticketsAfter);

        UUID draft = fx.event(organizer, "draft", 10, 10_000);
        fx.ticket(draft, "pending");
        assertThat(service.cancel(draft, actor)).contains(new NotCancellable(EventStatus.DRAFT));
        assertThat(eventRow(draft).get("status")).isEqualTo("draft");
        assertThat(statusCounts(draft)).isEqualTo(Map.of("pending", 1L));
    }

    @Test
    @DisplayName("[CT-F06-006][AC-F06-008][R13] evento de outro organizador ou inexistente: vazio, nada muda; participante: AccessDenied")
    void ownershipAndRole() {
        UUID event = published();
        fx.ticket(event, "confirmed");
        Actor other = new Actor(fx.user("organizer"), Role.ORGANIZER);
        assertThat(service.cancel(event, other)).isEmpty();
        assertThat(service.cancel(UUID.randomUUID(), actor)).isEmpty();
        UUID participant = fx.user("participant");
        assertThatThrownBy(() -> service.cancel(event, new Actor(participant, Role.PARTICIPANT)))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(eventRow(event).get("status")).isEqualTo("published");
        assertThat(statusCounts(event)).isEqualTo(Map.of("confirmed", 1L));
    }

    @Test
    @DisplayName("[INV-015] o cancelamento não toca ingressos de outros eventos, nem do mesmo organizador")
    void otherEventsUntouched() {
        UUID event = published();
        UUID sibling = published();
        fx.ticket(event, "pending");
        fx.ticket(sibling, "pending");
        fx.ticket(sibling, "confirmed");
        service.cancel(event, actor);
        assertThat(eventRow(sibling).get("status")).isEqualTo("published");
        assertThat(statusCounts(sibling)).isEqualTo(Map.of("pending", 1L, "confirmed", 1L));
    }

    @Test
    @DisplayName("o serviço abre a própria transação: chamado dentro de outra, recusa sem efeito")
    void refusesOuterTransaction() {
        UUID event = published();
        TransactionTemplate tx = new TransactionTemplate(transactions);
        assertThatThrownBy(() -> tx.executeWithoutResult(s -> service.cancel(event, actor)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(eventRow(event).get("status")).isEqualTo("published");
    }

    @Test
    @DisplayName("[TS-F06-003][CT-F06-004][AC-F06-006][INV-T01] 100 ingressos (40 confirmed, 40 pending, 20 declined): nenhum ativo logo após o retorno, bem abaixo de 10 s")
    void hundredTicketsWithinDeadline() {
        UUID event = published();
        UUID buyer = fx.user("participant");
        jdbc.update("""
                insert into tickets (id, code, event_id, participant_id, channel, price_cents, status)
                select gen_random_uuid(), 'BK' || replace(gen_random_uuid()::text, '-', ''), ?, ?, 'storefront', 10000,
                       case when g <= 40 then 'confirmed' when g <= 80 then 'pending' else 'declined' end
                  from generate_series(1, 100) g""", event, buyer);

        long start = System.nanoTime();
        Optional<CancellationResult> result = service.cancel(event, actor);
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(result).contains(new Cancelled(40, 40));
        Integer active = jdbc.queryForObject(
                "select count(*) from tickets where event_id = ? and status in ('pending','confirmed')", Integer.class, event);
        assertThat(active).isZero();
        assertThat(statusCounts(event)).isEqualTo(Map.of("refunded", 40L, "cancelled", 40L, "declined", 20L));
        assertThat(elapsed).as("duração medida: %s", elapsed).isLessThan(Duration.ofSeconds(10));
    }
}
