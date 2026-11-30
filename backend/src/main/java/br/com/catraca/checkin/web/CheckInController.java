package br.com.catraca.checkin.web;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import br.com.catraca.checkin.api.CheckInResult;
import br.com.catraca.checkin.api.CheckInService;
import br.com.catraca.checkin.domain.CheckInRules;
import br.com.catraca.identity.api.Actor;
import br.com.catraca.identity.api.CurrentActor;
import br.com.catraca.identity.api.Role;
import br.com.catraca.shared.error.ApiError;

/**
 * Check-in pela página de gestão (F05 spec §20). O papel ORGANIZER já é exigido pelo prefixo
 * {@code /api/organizer/**} da {@code SecurityConfiguration} (401 sem sessão, 403 participante);
 * o ator vem sempre da sessão ({@link CurrentActor}) e a posse do evento é aplicada no serviço,
 * no {@code WHERE} do lock. Do corpo só se lê {@code code}: {@code organizerId}, {@code status},
 * {@code checkedIn} ou qualquer outro campo é ignorado.
 *
 * <p>As cinco saídas da R10 respondem 200 {@code {"outcome","message"}}. Evento alheio,
 * inexistente ou com id malformado responde 404 {@code not_found}, sem mensagem da precedência.
 */
@RestController
class CheckInController {

    private final CheckInService service;
    private final CurrentActor currentActor;

    CheckInController(CheckInService service, CurrentActor currentActor) {
        this.service = service;
        this.currentActor = currentActor;
    }

    /** Corpo da resposta: saída interna e mensagem literal (a interface só exibe a mensagem). */
    record CheckInResponse(String outcome, String message) {

        static CheckInResponse of(CheckInResult result) {
            return new CheckInResponse(result.outcome().name(), result.message());
        }
    }

    @PostMapping("/api/organizer/events/{eventId}/check-ins")
    ResponseEntity<?> checkIn(@PathVariable String eventId, @RequestBody(required = false) Map<String, Object> body) {
        Actor actor = currentActor.require(Role.ORGANIZER);
        Object raw = body == null ? null : body.get("code");
        // Só string: número JSON, nulo ou ausente é inválido (não é convertido para texto).
        String code = raw instanceof String s ? s : null;
        if (CheckInRules.normalizeCode(code).isEmpty()) {
            return invalidCode();
        }
        Optional<UUID> event = parse(eventId);
        Optional<CheckInResult> result = event.flatMap(id -> service.checkIn(id, code, actor));
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError("not_found", "Evento não encontrado."));
        }
        return ResponseEntity.ok(CheckInResponse.of(result.get()));
    }

    static ResponseEntity<ApiError> invalidCode() {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ApiError("invalid_request",
                "Informe o código do ingresso (até " + CheckInRules.MAX_CODE_LENGTH + " caracteres)."));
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
