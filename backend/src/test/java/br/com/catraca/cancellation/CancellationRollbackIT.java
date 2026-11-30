package br.com.catraca.cancellation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import br.com.catraca.cancellation.api.EventCancellationService;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.support.integration.Fixtures;
import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.tickets.api.TicketLifecycle;

/**
 * Atomicidade de T-11 (F06 spec §17; ADR-007): falha técnica depois de {@code markCancelled} e
 * antes do commit desfaz tudo; o evento continua publicado e os ingressos intactos.
 */
@IntegrationTest
class CancellationRollbackIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EventCancellationService service;
    @MockitoSpyBean
    private TicketLifecycle lifecycle;

    @Test
    @DisplayName("[TS-F06-001][T-11] falha na transição dos ingressos desfaz o cancelamento do evento")
    void failureRollsBackEverything() {
        Fixtures fx = new Fixtures(jdbc);
        UUID organizer = fx.user("organizer");
        UUID event = fx.event(organizer, "published", 10, 10_000);
        UUID pending = fx.ticket(event, "pending");
        UUID confirmed = fx.ticket(event, "confirmed");
        doThrow(new IllegalStateException("falha simulada no lote")).when(lifecycle).cancelAllForEvent(eq(event));

        assertThatThrownBy(() -> service.cancel(event, new Actor(organizer, Role.ORGANIZER)))
                .hasMessageContaining("falha simulada");

        assertThat(jdbc.queryForMap("select status, cancelled_at from events where id = ?", event))
                .containsEntry("status", "published").containsEntry("cancelled_at", null);
        assertThat(jdbc.queryForObject("select status from tickets where id = ?", String.class, pending)).isEqualTo("pending");
        assertThat(jdbc.queryForObject("select status from tickets where id = ?", String.class, confirmed)).isEqualTo("confirmed");
    }
}
