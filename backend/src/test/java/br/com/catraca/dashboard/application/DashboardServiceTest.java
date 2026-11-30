package br.com.catraca.dashboard.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.dashboard.persistence.JdbcDashboardMetrics;
import br.com.catraca.dashboard.persistence.JdbcDashboardMetrics.Row;
import br.com.catraca.events.api.EventStatus;

/** Fronteira transacional do serviço (F07 spec §21; ADR-010): leitura numa transação READ ONLY. */
class DashboardServiceTest {

    private final JdbcDashboardMetrics query = mock(JdbcDashboardMetrics.class);
    private final PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
    private final DashboardService service = new DashboardService(query, transactions);

    @Test
    @DisplayName("[TS-F07-003][AC-F07-014] a consulta roda numa transação READ ONLY em READ COMMITTED")
    void readOnlyTransaction() {
        UUID event = UUID.randomUUID();
        UUID organizer = UUID.randomUUID();
        EventMetrics expected = new EventMetrics(3, 0, 1, 0, 35_000, 0);
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(query.find(event, organizer)).thenReturn(Optional.of(new Row(expected, 3, 3, EventStatus.PUBLISHED)));

        assertThat(service.metrics(event, organizer)).contains(expected);

        ArgumentCaptor<TransactionDefinition> definition = ArgumentCaptor.forClass(TransactionDefinition.class);
        org.mockito.Mockito.verify(transactions).getTransaction(definition.capture());
        assertThat(definition.getValue().isReadOnly()).isTrue();
        assertThat(definition.getValue().getIsolationLevel()).isEqualTo(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Test
    @DisplayName("[TS-F07-001][R13] evento alheio ou inexistente: vazio (o controlador responde 404)")
    void notOwnedIsEmpty() {
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(query.find(any(), any())).thenReturn(Optional.empty());
        assertThat(service.metrics(UUID.randomUUID(), UUID.randomUUID())).isEmpty();
    }

    @Test
    @DisplayName("[TS-F07-001] ocupação acima da lotação não é corrigida pelo serviço: os números da consulta passam intactos")
    void overbookingIsNotRewritten() {
        UUID event = UUID.randomUUID();
        UUID organizer = UUID.randomUUID();
        EventMetrics raw = new EventMetrics(6, 0, 0, 0, 60_000, 0);
        when(transactions.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(query.find(event, organizer)).thenReturn(Optional.of(new Row(raw, 5, 6, EventStatus.PUBLISHED)));
        assertThat(service.metrics(event, organizer)).contains(raw);
    }
}
