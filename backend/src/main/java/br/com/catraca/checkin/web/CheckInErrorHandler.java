package br.com.catraca.checkin.web;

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
 * Erros da rota de check-in (F05 spec §20), só para {@link CheckInController}. Erro técnico nunca
 * vira mensagem da R10: lock timeout ou deadlock respondem 503 genérico (a transação foi desfeita
 * e nada foi registrado); demais falhas de banco seguem o 500 do {@code DataErrorHandler}.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = CheckInController.class)
class CheckInErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(CheckInErrorHandler.class);

    @ExceptionHandler(PessimisticLockingFailureException.class)
    ResponseEntity<ApiError> busy(PessimisticLockingFailureException e) {
        log.warn("checkin.error type={} reason=lock_conflict", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ApiError("service_unavailable", "Serviço temporariamente indisponível. Tente novamente."));
    }

    /** Corpo ausente, JSON malformado ou que não é objeto. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return CheckInController.invalidCode();
    }
}
