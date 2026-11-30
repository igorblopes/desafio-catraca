package br.com.catraca.cancellation.web;

import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.cancellation.api.CancellationResult;
import br.com.catraca.cancellation.api.CancellationResult.Cancelled;
import br.com.catraca.cancellation.api.CancellationResult.NotCancellable;
import br.com.catraca.cancellation.api.EventCancellationService;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.shared.error.ApiError;

/**
 * Cancelamento pela página de gestão (F06 spec §20). O papel ORGANIZER já é exigido pelo prefixo
 * {@code /api/organizer/**} da {@code SecurityConfiguration} (401 sem sessão, 403 participante; a
 * chave de parceiro não autentica nessa rota). O ator vem sempre da sessão e a posse é aplicada no
 * serviço, no {@code WHERE} do lock. A rota não lê corpo: {@code organizerId} ou qualquer outro
 * campo enviado é ignorado.
 *
 * <ul>
 *   <li>200 {@code {"status":"cancelled","pendingCancelled":n,"confirmedRefunded":m}}</li>
 *   <li>404 {@code not_found}: inexistente, de outro organizador ou id malformado</li>
 *   <li>409 {@code not_cancellable}: rascunho ou já cancelado (repetição não duplica efeitos)</li>
 * </ul>
 */
@RestController
class CancellationController {

    private final EventCancellationService service;
    private final CurrentActor currentActor;

    CancellationController(EventCancellationService service, CurrentActor currentActor) {
        this.service = service;
        this.currentActor = currentActor;
    }

    record CancelledResponse(String status, int pendingCancelled, int confirmedRefunded) {
    }

    @PostMapping("/api/organizer/events/{eventId}/cancel")
    ResponseEntity<?> cancel(@PathVariable String eventId) {
        Actor actor = currentActor.require(Role.ORGANIZER);
        Optional<CancellationResult> result = parse(eventId).flatMap(id -> service.cancel(id, actor));
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("not_found", "Evento não encontrado."));
        }
        return switch (result.get()) {
            case Cancelled c -> ResponseEntity.ok(new CancelledResponse("cancelled", c.pendingCancelled(),
                    c.confirmedRefunded()));
            case NotCancellable n -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError("not_cancellable", "Só um evento publicado pode ser cancelado."));
        };
    }

    /** Id malformado é tratado como evento inexistente (404), nunca como 400/500. */
    private static Optional<UUID> parse(String raw) {
        try {
            UUID id = UUID.fromString(raw);
            return id.toString().equalsIgnoreCase(raw) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
