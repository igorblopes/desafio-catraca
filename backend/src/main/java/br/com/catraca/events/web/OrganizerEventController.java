package br.com.catraca.events.web;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.events.application.EventManagementService;
import br.com.catraca.events.domain.EventRejectedException;
import br.com.catraca.events.domain.EventRejectedException.Reason;
import br.com.catraca.events.web.EventResponses.OrganizerEvent;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;

/**
 * Gestão de eventos do organizador (F02 spec §20; CAP-F02-004). O papel já é exigido pelo
 * prefixo {@code /api/organizer/**} da {@code SecurityConfiguration} (F01/FND); aqui o ator é
 * lido da sessão por {@link CurrentActor} e a posse é aplicada no serviço e no SQL. Evento
 * alheio, inexistente ou com id malformado responde 404 {@code not_found}, sem dados.
 */
@RestController
@RequestMapping("/api/organizer/events")
class OrganizerEventController {

    private final EventManagementService service;
    private final CurrentActor currentActor;

    OrganizerEventController(EventManagementService service, CurrentActor currentActor) {
        this.service = service;
        this.currentActor = currentActor;
    }

    @GetMapping
    List<OrganizerEvent> list() {
        return service.listOwned(organizerId()).stream().map(OrganizerEvent::of).toList();
    }

    @PostMapping
    ResponseEntity<OrganizerEvent> create(@RequestBody Map<String, Object> body) {
        UUID organizerId = organizerId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(OrganizerEvent.of(service.create(organizerId, EventResponses.input(body))));
    }

    @GetMapping("/{eventId}")
    OrganizerEvent get(@PathVariable String eventId) {
        UUID organizerId = organizerId();
        return OrganizerEvent.of(service.findOwned(organizerId, id(eventId)));
    }

    @PutMapping("/{eventId}")
    OrganizerEvent update(@PathVariable String eventId, @RequestBody Map<String, Object> body) {
        UUID organizerId = organizerId();
        return OrganizerEvent.of(service.update(organizerId, id(eventId), EventResponses.input(body)));
    }

    @PostMapping("/{eventId}/publish")
    OrganizerEvent publish(@PathVariable String eventId) {
        UUID organizerId = organizerId();
        return OrganizerEvent.of(service.publish(organizerId, id(eventId)));
    }

    private UUID organizerId() {
        return currentActor.require(Role.ORGANIZER).id();
    }

    private static UUID id(String raw) {
        return EventIds.parse(raw).orElseThrow(() -> new EventRejectedException(Reason.NOT_FOUND));
    }
}
