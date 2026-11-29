package br.com.catraca.tickets.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.catraca.shared.error.ApiError;

/**
 * Erros técnicos e de corpo nas rotas do participante (F03 spec §17). Lock timeout ou deadlock
 * respondem 503 genérico, sem efeito parcial (a transação da compra foi desfeita) e nunca como
 * {@code sold_out}. Demais falhas de banco seguem o 500 do {@code DataErrorHandler}.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = ParticipantTicketController.class)
class TicketErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(TicketErrorHandler.class);

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> busy(PessimisticLockingFailureException e) {
        log.warn("purchase.error type={} reason=lock_conflict", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiError("service_unavailable", "Serviço temporariamente indisponível. Tente novamente."));
    }

    /** Corpo ausente, JSON malformado ou que não é objeto. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ApiError("invalid_request", "Corpo da requisição inválido."));
    }
}
