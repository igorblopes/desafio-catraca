package br.com.catraca.events.web;

import java.util.List;
import java.util.Map;

import br.com.catraca.events.api.EventView;
import br.com.catraca.events.api.PublicEventView;
import br.com.catraca.events.domain.EventInput;

/**
 * Corpos JSON das rotas de eventos (F02 spec §20). Datas em ISO-8601 UTC ({@code Instant}),
 * dinheiro em centavos inteiros e status com o literal minúsculo do banco. A projeção pública e
 * a privada são tipos distintos: a vitrine nunca recebe dono, lotação nem status.
 */
final class EventResponses {

    private EventResponses() {
    }

    /** {@code EventView} da gestão (somente para o dono). */
    record OrganizerEvent(String id, String organizerId, String name, String startsAt, String venue, int capacity,
            long priceCents, String status) {

        static OrganizerEvent of(EventView e) {
            return new OrganizerEvent(e.id().toString(), e.organizerId().toString(), e.name(),
                    e.startsAt().toString(), e.venue(), e.capacity(), e.priceCents(), e.status().value());
        }
    }

    /** {@code PublicEventView}: mesmos campos que a API de parceiros usará (F04). */
    record PublicEvent(String id, String name, String startsAt, String venue, long priceCents, int availableSeats) {

        static PublicEvent of(PublicEventView e) {
            return new PublicEvent(e.id().toString(), e.name(), e.startsAt().toString(), e.venue(), e.priceCents(),
                    e.availableSeats());
        }
    }

    /** 422 com os campos inválidos (B-F02-01). */
    record ValidationError(String error, String message, List<String> fields) {
    }

    /**
     * Lê só os campos editáveis do corpo. {@code id}, {@code organizerId}, {@code status} e
     * qualquer outro campo enviado são ignorados: o servidor os determina.
     */
    static EventInput input(Map<String, Object> body) {
        return new EventInput(body.get("name"), body.get("startsAt"), body.get("venue"), body.get("capacity"),
                body.get("priceCents"));
    }
}
