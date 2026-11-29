package br.com.catraca.events.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import br.com.catraca.events.api.EventQueries;
import br.com.catraca.events.api.EventSummary;
import br.com.catraca.events.api.EventView;
import br.com.catraca.events.api.PublicEventView;
import br.com.catraca.events.api.spi.OccupancyQuery;
import br.com.catraca.events.domain.EventRules;
import br.com.catraca.events.persistence.EventRepository;

/**
 * Implementação única de {@link EventQueries} (C-03; TASK-F02-005). As vagas disponíveis vêm de
 * {@link OccupancyQuery}, implementada pelo módulo {@code tickets} a partir dos ingressos reais
 * ({@code pending} + {@code confirmed}): não existe contador nem segunda fonte de verdade.
 * Leitura sem lock: o número exibido é informativo; a compra (F03) decide sob lock.
 */
@Service
class EventQueryService implements EventQueries {

    private final EventRepository events;
    private final OccupancyQuery occupancy;

    EventQueryService(EventRepository events, OccupancyQuery occupancy) {
        this.events = events;
        this.occupancy = occupancy;
    }

    @Override
    public List<PublicEventView> listPublished() {
        return events.listPublished().stream().map(this::toPublic).toList();
    }

    @Override
    public Optional<PublicEventView> findPublished(UUID eventId) {
        return events.findPublished(eventId).map(this::toPublic);
    }

    @Override
    public Optional<EventView> findOwned(UUID eventId, UUID organizerId) {
        return events.findOwned(eventId, requireOwner(organizerId));
    }

    @Override
    public List<EventView> listOwned(UUID organizerId) {
        return events.listOwned(requireOwner(organizerId));
    }

    @Override
    public List<EventSummary> findSummaries(Collection<UUID> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return List.of();
        }
        return events.findSummaries(eventIds);
    }

    private PublicEventView toPublic(EventView event) {
        int available = EventRules.availableSeats(event.status(), event.capacity(),
                occupancy.countOccupied(event.id()));
        return new PublicEventView(event.id(), event.name(), event.startsAt(), event.venue(), event.priceCents(),
                available);
    }

    private static UUID requireOwner(UUID organizerId) {
        if (organizerId == null) {
            throw new IllegalArgumentException("organizerId é obrigatório");
        }
        return organizerId;
    }
}
