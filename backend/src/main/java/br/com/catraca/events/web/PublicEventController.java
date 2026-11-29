package br.com.catraca.events.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.events.api.EventQueries;
import br.com.catraca.events.domain.EventRejectedException;
import br.com.catraca.events.domain.EventRejectedException.Reason;
import br.com.catraca.events.web.EventResponses.PublicEvent;

/**
 * Vitrine pública, sem login (F02 spec §20; B-F02-06, B-F02-07). Usa a mesma
 * {@link EventQueries} que a API de parceiros (F04) usará: mesmo conjunto e mesmas vagas.
 */
@RestController
@RequestMapping("/api/public/events")
class PublicEventController {

    private final EventQueries queries;

    PublicEventController(EventQueries queries) {
        this.queries = queries;
    }

    @GetMapping
    List<PublicEvent> list() {
        return queries.listPublished().stream().map(PublicEvent::of).toList();
    }

    /** Rascunho, cancelado, inexistente e id malformado: 404 {@code not_found}. */
    @GetMapping("/{eventId}")
    PublicEvent get(@PathVariable String eventId) {
        return EventIds.parse(eventId)
                .flatMap(queries::findPublished)
                .map(PublicEvent::of)
                .orElseThrow(() -> new EventRejectedException(Reason.NOT_FOUND));
    }
}
