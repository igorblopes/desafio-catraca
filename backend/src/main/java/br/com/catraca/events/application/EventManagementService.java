package br.com.catraca.events.application;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.catraca.events.api.EventLocks;
import br.com.catraca.events.api.EventSnapshot;
import br.com.catraca.events.api.EventView;
import br.com.catraca.events.api.spi.OccupancyQuery;
import br.com.catraca.events.domain.EventDetails;
import br.com.catraca.events.domain.EventInput;
import br.com.catraca.events.domain.EventRejectedException;
import br.com.catraca.events.domain.EventRejectedException.Reason;
import br.com.catraca.events.domain.EventRules;
import br.com.catraca.events.persistence.EventRepository;

/**
 * Gestão de eventos pelo organizador dono (CAP-F02-004; B-F02-01..03; T-08, T-09, T-14).
 *
 * <p>O {@code organizerId} recebido é sempre o do ator da sessão ({@code CurrentActor}, F01): o
 * corpo da requisição nunca escolhe dono, id nem status. Toda escrita sobre evento existente
 * segue o protocolo P2 da FND: {@link EventLocks#lockOwnedForUpdate} primeiro (o mesmo lock que a
 * compra da F03 usará), depois a contagem de ocupadas, depois o UPDATE condicional, tudo numa
 * transação. Assim uma compra concorrente nunca ocupa vaga entre a contagem e a nova lotação.
 */
@Service
public class EventManagementService {

    private static final Logger log = LoggerFactory.getLogger(EventManagementService.class);

    private final EventRepository events;
    private final EventLocks locks;
    private final OccupancyQuery occupancy;
    private final EventRules rules;

    EventManagementService(EventRepository events, EventLocks locks, OccupancyQuery occupancy, Clock clock) {
        this.events = events;
        this.locks = locks;
        this.occupancy = occupancy;
        this.rules = new EventRules(clock);
    }

    /** B-F02-01: valida e grava em {@code draft} com o dono = ator. Sem lock (evento novo). */
    @Transactional
    public EventView create(UUID organizerId, EventInput input) {
        EventDetails details = rules.validate(input);
        UUID id = UUID.randomUUID();
        events.insertDraft(id, organizerId, details);
        log.info("event.created eventId={}", id);
        return events.findOwned(id, organizerId).orElseThrow();
    }

    /**
     * B-F02-02: lock do dono, recusa se cancelado, valida, confere a lotação contra as ocupadas
     * (contadas depois do lock) e grava. Qualquer recusa desfaz a transação inteira: não há
     * alteração parcial.
     */
    @Transactional
    public EventView update(UUID organizerId, UUID eventId, EventInput input) {
        EventSnapshot current = lockOwned(organizerId, eventId);
        EventRules.requireNotCancelled(current.status());
        EventDetails details = rules.validate(input);
        int occupied = occupancy.countOccupied(eventId);
        if (!EventRules.canChangeCapacity(details.capacity(), occupied)) {
            log.info("event.capacity_rejected eventId={} requested={} occupied={}", eventId, details.capacity(),
                    occupied);
            throw new EventRejectedException(Reason.CAPACITY_BELOW_OCCUPIED);
        }
        if (!events.updateDetails(eventId, organizerId, details)) {
            // Inalcançável com o lock: o status não muda entre o lock e o UPDATE.
            throw new EventRejectedException(Reason.EVENT_CANCELLED);
        }
        log.info("event.updated eventId={}", eventId);
        return events.findOwned(eventId, organizerId).orElseThrow();
    }

    /** B-F02-03: {@code draft -> published}; publicado ou cancelado é recusado (409). */
    @Transactional
    public EventView publish(UUID organizerId, UUID eventId) {
        EventSnapshot current = lockOwned(organizerId, eventId);
        EventRules.requirePublishable(current.status());
        if (!events.publishDraft(eventId, organizerId)) {
            throw new EventRejectedException(Reason.INVALID_TRANSITION);
        }
        log.info("event.published eventId={}", eventId);
        return events.findOwned(eventId, organizerId).orElseThrow();
    }

    /** B-F02-04: só os eventos do ator, em todos os status. */
    public List<EventView> listOwned(UUID organizerId) {
        return events.listOwned(organizerId);
    }

    /** B-F02-05: evento do ator ou 404, sem revelar se o evento existe para outro dono. */
    public EventView findOwned(UUID organizerId, UUID eventId) {
        return events.findOwned(eventId, organizerId).orElseThrow(() -> notFound(organizerId, eventId));
    }

    private EventSnapshot lockOwned(UUID organizerId, UUID eventId) {
        return locks.lockOwnedForUpdate(eventId, organizerId).orElseThrow(() -> notFound(organizerId, eventId));
    }

    private static EventRejectedException notFound(UUID organizerId, UUID eventId) {
        // Inexistente e alheio são tratados igual (ADR-008); o log registra a tentativa sem dados pessoais.
        log.info("authz.denied resource=event eventId={} actorId={}", eventId, organizerId);
        return new EventRejectedException(Reason.NOT_FOUND);
    }
}
