package br.com.catraca.cancellation.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.catraca.shared.error.ApiError;

/**
 * Erros técnicos da rota de cancelamento, só para {@link CancellationController} (advice restrito
 * para não alterar respostas de outras rotas). Lock timeout ou deadlock: a transação foi desfeita,
 * o evento continua publicado e nada mudou; responde 503 genérico, nunca um erro de negócio.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = CancellationController.class)
class CancellationErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(CancellationErrorHandler.class);

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> busy(PessimisticLockingFailureException e) {
        log.warn("event.cancel_error type={} reason=lock_conflict", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiError("service_unavailable", "Serviço temporariamente indisponível. Tente novamente."));
    }
}
