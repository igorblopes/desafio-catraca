package br.com.catraca.partnerapi.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.events.api.EventQueries;
import br.com.catraca.identity.api.Partner;
import br.com.catraca.partnerapi.web.PartnerDtos.PartnerEvent;
import br.com.catraca.partnerapi.web.PartnerDtos.PartnerTicket;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.PurchaseService;
import br.com.catraca.tickets.api.TicketQueries;

/**
 * Adaptador HTTP do contrato fixo {@code /api/partner/*} (CAP-F04-001; F04 spec §20). Só adapta:
 * a autenticação pela chave já aconteceu no {@code PartnerKeyFilter} da F01 (401 antes de tudo),
 * a compra é o mesmo {@link PurchaseService} da vitrine (INV-013: lock, status, vagas e regra de
 * cartão são dele), a listagem é {@link EventQueries#listPublished()} sem filtro próprio e a
 * consulta é {@link TicketQueries#findById} sem filtro de canal nem de parceiro. Nenhuma regra de
 * negócio, transação, SQL ou acesso a {@code payments} vive aqui (AC-F04-016).
 *
 * <p>Precedência da compra (spec §14): 401 (filtro) → 422 corpo (inclui e-mail e cartão) → 404
 * evento → 409 esgotado. Corpo ilegível ou sem {@code Content-Type} JSON vira 422 no
 * {@link PartnerErrorMapper} antes de chegar aqui; id de evento malformado é tratado como evento
 * inexistente, mas só depois da validação do corpo (o {@code PurchaseService} valida antes de
 * olhar o evento).
 */
@RestController
@RequestMapping("/api/partner")
class PartnerApiController {

    private static final Logger log = LoggerFactory.getLogger(PartnerApiController.class);

    private final EventQueries events;
    private final PurchaseService purchases;
    private final TicketQueries tickets;

    PartnerApiController(EventQueries events, PurchaseService purchases, TicketQueries tickets) {
        this.events = events;
        this.purchases = purchases;
        this.tickets = tickets;
    }

    /** Publicados e não cancelados, inclusive esgotados; array na raiz. */
    @GetMapping("/events")
    List<PartnerEvent> events() {
        return events.listPublished().stream().map(PartnerEvent::of).toList();
    }

    @PostMapping("/events/{eventId}/purchases")
    ResponseEntity<?> purchase(@AuthenticationPrincipal Partner partner, @PathVariable String eventId,
            @RequestBody(required = false) Map<String, Object> body) {
        if (body == null) {
            return PartnerErrorMapper.invalidRequest();
        }
        // Só string: número, booleano ou nulo JSON não são convertidos para texto (o serviço recusa nulo).
        String buyerEmail = body.get("buyerEmail") instanceof String s ? s : null;
        String cardNumber = body.get("cardNumber") instanceof String s ? s : null;
        UUID event = PartnerIds.parse(eventId).orElse(null);

        PurchaseResult result = purchases.purchase(PurchaseCommand.partner(event, partner.id(), buyerEmail, cardNumber));
        log.info("partner.purchase partnerId={} eventId={} result={}", partner.id(), event,
                result.getClass().getSimpleName());
        return PartnerErrorMapper.toResponse(result);
    }

    /** Ingresso de qualquer canal (P02 "qualquer canal"); inexistente e malformado = 404. */
    @GetMapping("/tickets/{ticketId}")
    ResponseEntity<?> ticket(@PathVariable String ticketId) {
        Optional<PartnerTicket> ticket = PartnerIds.parse(ticketId).flatMap(tickets::findById).map(PartnerTicket::of);
        return ticket.<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(PartnerErrorMapper::ticketNotFound);
    }
}
