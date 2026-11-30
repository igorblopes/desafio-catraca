package br.com.catraca.dashboard.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.dashboard.api.DashboardQuery;
import br.com.catraca.dashboard.api.EventMetrics;
import br.com.catraca.dashboard.persistence.JdbcDashboardMetrics;
import br.com.catraca.dashboard.persistence.JdbcDashboardMetrics.Row;

/**
 * CAP-F07-001 (C-14). A leitura roda numa transação {@code READ ONLY} própria (ADR-010, F07 spec
 * §21): o PostgreSQL recusa qualquer escrita nela, e a consulta é uma única instrução, então os
 * indicadores vêm de um único snapshot (ver {@link JdbcDashboardMetrics}). Nada é guardado em
 * cache: cada chamada (cada recarga da página) lê o estado atual dos ingressos.
 */
@Service
class DashboardService implements DashboardQuery {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final JdbcDashboardMetrics metrics;
    private final TransactionTemplate tx;

    DashboardService(JdbcDashboardMetrics metrics, PlatformTransactionManager transactions) {
        this.metrics = metrics;
        this.tx = new TransactionTemplate(transactions);
        this.tx.setReadOnly(true);
        this.tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Optional<EventMetrics> metrics(UUID eventId, UUID organizerId) {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(organizerId, "organizerId");
        Optional<Row> row = tx.execute(status -> metrics.find(eventId, organizerId));
        if (row == null || row.isEmpty()) {
            log.info("authz.denied resource=dashboard eventId={} actorId={}", eventId, organizerId);
            return Optional.empty();
        }
        Row r = row.get();
        if (r.occupied() > r.capacity()) {
            // INV-001 violada (overselling): o painel não corrige nem esconde; registra para investigação.
            log.error("dashboard.occupancy_exceeds_capacity eventId={} capacity={} occupied={}", eventId,
                    r.capacity(), r.occupied());
        }
        log.debug("dashboard.viewed eventId={} organizerId={}", eventId, organizerId);
        return Optional.of(r.metrics());
    }
}
