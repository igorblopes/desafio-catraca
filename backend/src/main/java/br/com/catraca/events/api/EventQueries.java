package br.com.catraca.events.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consultas de eventos compartilhadas (C-03; CAP-F02-001 e CAP-F02-003). Somente leitura e sem
 * lock: decisões sobre lotação, preço ou status usam {@link EventLocks} dentro da transação.
 *
 * <p>A regra de visibilidade pública (publicado e não cancelado) e a fórmula de vagas
 * disponíveis ({@code max(0, capacity - ocupadas)}, ocupadas = {@code pending} +
 * {@code confirmed} via {@code OccupancyQuery}) vivem só aqui: vitrine (F02/F03) e API de
 * parceiros (F04) devem usar esta interface, nunca recalcular.
 */
public interface EventQueries {

    /** Publicados e não cancelados, por {@code startsAt} crescente, inclusive esgotados. */
    List<PublicEventView> listPublished();

    /** Vazio para evento inexistente, em rascunho ou cancelado. */
    Optional<PublicEventView> findPublished(UUID eventId);

    /** Vazio para evento inexistente ou de outro organizador (INV-011). */
    Optional<EventView> findOwned(UUID eventId, UUID organizerId);

    /** Todos os eventos do organizador, em todos os status, por {@code startsAt} crescente. */
    List<EventView> listOwned(UUID organizerId);

    /**
     * Nome, data e status dos eventos pedidos, em qualquer status (F03, aditivo). Ids inexistentes
     * são omitidos. Para exibir eventos já ligados a um recurso autorizado pelo chamador (ex.: os
     * ingressos do próprio participante); não é lista pública.
     */
    List<EventSummary> findSummaries(Collection<UUID> eventIds);
}
