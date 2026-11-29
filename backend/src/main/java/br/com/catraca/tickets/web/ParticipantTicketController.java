package br.com.catraca.tickets.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.events.api.EventQueries;
import br.com.catraca.events.api.EventSummary;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.shared.error.ApiError;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.PurchaseService;
import br.com.catraca.tickets.api.TicketQueries;
import br.com.catraca.tickets.api.TicketView;

/**
 * Adaptador da vitrine para o participante (F03 spec §20). O papel é exigido pelo prefixo
 * {@code /api/me/**} da {@code SecurityConfiguration}; o comprador é sempre o ator da sessão
 * ({@link CurrentActor}), e campos do corpo além de {@code cardNumber} (participantId, preço,
 * status, quantidade, código) são ignorados. A compra delega ao mesmo {@link PurchaseService} da
 * API de parceiros; este adaptador só traduz o resultado para HTTP.
 */
@RestController
@RequestMapping("/api/me")
class ParticipantTicketController {

    private static final Logger log = LoggerFactory.getLogger(ParticipantTicketController.class);

    private final PurchaseService purchases;
    private final TicketQueries tickets;
    private final EventQueries events;
    private final CurrentActor currentActor;

    ParticipantTicketController(PurchaseService purchases, TicketQueries tickets, EventQueries events,
            CurrentActor currentActor) {
        this.purchases = purchases;
        this.tickets = tickets;
        this.events = events;
        this.currentActor = currentActor;
    }

    /** Resposta da compra: 202, sem esperar o gateway. */
    record PurchaseResponse(UUID ticketId, String code, String status, UUID eventId, long priceCents) {
    }

    /** Linha de "Meus ingressos": valor da API em {@code status}; o rótulo é da interface. */
    record MyTicket(UUID ticketId, String code, UUID eventId, String eventName, String status, long priceCents,
            boolean checkedIn, Instant createdAt) {
    }

    @PostMapping("/events/{eventId}/purchases")
    ResponseEntity<?> purchase(@PathVariable String eventId, @RequestBody(required = false) Map<String, Object> body) {
        UUID participantId = currentActor.require(Role.PARTICIPANT).id();
        Object card = body == null ? null : body.get("cardNumber");
        // Só string: número JSON, nulo ou ausente é inválido (não é convertido para texto).
        String cardNumber = card instanceof String s ? s : null;
        Optional<UUID> event = Ids.parse(eventId);
        if (cardNumber == null) {
            return invalidCard();
        }
        if (event.isEmpty()) {
            // Id malformado = evento inexistente, depois do cartão (precedência 422 → 404 → 409).
            PurchaseResult checked = purchases.purchase(PurchaseCommand.storefront(null, participantId, cardNumber));
            return toResponse(checked);
        }
        return toResponse(purchases.purchase(PurchaseCommand.storefront(event.get(), participantId, cardNumber)));
    }

    @GetMapping("/tickets")
    List<MyTicket> myTickets() {
        UUID participantId = currentActor.require(Role.PARTICIPANT).id();
        return withEventNames(tickets.listByParticipant(participantId));
    }

    @GetMapping("/tickets/{ticketId}")
    ResponseEntity<?> myTicket(@PathVariable String ticketId) {
        UUID participantId = currentActor.require(Role.PARTICIPANT).id();
        Optional<TicketView> ticket = Ids.parse(ticketId).flatMap(tickets::findById)
                .filter(t -> participantId.equals(t.participantId()));
        if (ticket.isEmpty()) {
            // Alheio e inexistente respondem igual (INV-014; ADR-008).
            log.info("authz.denied resource=ticket ticketId={} actorId={}", ticketId, participantId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("ticket_not_found", "Ingresso não encontrado."));
        }
        return ResponseEntity.ok(withEventNames(List.of(ticket.get())).getFirst());
    }

    private List<MyTicket> withEventNames(List<TicketView> list) {
        Map<UUID, String> names = events.findSummaries(list.stream().map(TicketView::eventId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(EventSummary::id, EventSummary::name, (a, b) -> a));
        Function<TicketView, MyTicket> row = t -> new MyTicket(t.id(), t.code(), t.eventId(),
                names.getOrDefault(t.eventId(), ""), t.status().value(), t.priceCents(), t.checkedIn(), t.createdAt());
        return list.stream().map(row).toList();
    }

    private static ResponseEntity<?> toResponse(PurchaseResult result) {
        return switch (result) {
            case PurchaseResult.Accepted accepted -> {
                TicketView t = accepted.ticket();
                yield ResponseEntity.status(HttpStatus.ACCEPTED).body(
                        new PurchaseResponse(t.id(), t.code(), t.status().value(), t.eventId(), t.priceCents()));
            }
            case PurchaseResult.InvalidRequest invalid -> invalidCard();
            case PurchaseResult.EventNotAvailable none -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("event_not_available", "Evento indisponível para compra."));
            case PurchaseResult.SoldOut soldOut -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError("sold_out", "Ingressos esgotados"));
        };
    }

    private static ResponseEntity<ApiError> invalidCard() {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ApiError("invalid_request",
                "Número do cartão inválido: informe exatamente 16 dígitos, sem espaços nem hífens."));
    }
}
