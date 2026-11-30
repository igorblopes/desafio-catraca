package br.com.catraca.dashboard.api;

import java.util.Optional;
import java.util.UUID;

/**
 * C-14 (integration-contracts.md): indicadores de um evento do organizador. Somente leitura: uma
 * única instrução SQL numa transação {@code READ ONLY} (ADR-010), sem nenhuma escrita.
 */
public interface DashboardQuery {

    /**
     * @param eventId evento pedido
     * @param organizerId organizador autenticado (vem sempre da sessão)
     * @return os indicadores, ou vazio se o evento não existe ou é de outro organizador (a posse
     *         está no {@code WHERE}, então as duas situações são indistinguíveis)
     */
    Optional<EventMetrics> metrics(UUID eventId, UUID organizerId);
}
