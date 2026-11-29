package br.com.catraca.events.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.catraca.events.domain.EventRejectedException;
import br.com.catraca.events.domain.InvalidEventException;
import br.com.catraca.events.web.EventResponses.ValidationError;
import br.com.catraca.shared.error.ApiError;

/** Erros das rotas de eventos no formato interno {@code {"error","message"}} (F02 spec §20). */
@RestControllerAdvice(assignableTypes = { OrganizerEventController.class, PublicEventController.class })
class EventErrorHandler {

    @ExceptionHandler(InvalidEventException.class)
    ResponseEntity<ValidationError> invalid(InvalidEventException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ValidationError("invalid_request",
                "Dados inválidos: " + String.join(", ", e.fields()) + ". Informe nome (até 120 caracteres), "
                        + "data e hora de início no futuro, local (até 200 caracteres), lotação inteira de no mínimo 1 "
                        + "e preço maior que zero.",
                e.fields()));
    }

    /** Corpo ausente, JSON malformado ou que não é objeto. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ApiError("invalid_request", "Corpo da requisição inválido."));
    }

    @ExceptionHandler(EventRejectedException.class)
    ResponseEntity<ApiError> rejected(EventRejectedException e) {
        return switch (e.reason()) {
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("not_found", "Evento não encontrado."));
            case EVENT_CANCELLED -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError("event_cancelled", "Evento cancelado não pode ser alterado nem publicado."));
            case CAPACITY_BELOW_OCCUPIED -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError("capacity_below_occupied",
                            "A lotação não pode ficar abaixo das vagas já ocupadas."));
            case INVALID_TRANSITION -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError("invalid_transition", "O evento já está publicado."));
        };
    }
}
