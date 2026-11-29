package br.com.catraca.shared.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converte falhas de banco em 500 genérico, sem stack trace nem mensagem do banco na resposta
 * (FND spec §23 e §24). Falha técnica nunca vira resultado de negócio.
 */
@RestControllerAdvice
public class DataErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(DataErrorHandler.class);

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> onDataAccess(DataAccessException e) {
        log.error("{} type={}", eventName(e), e.getClass().getSimpleName(), e);
        String requestId = MDC.get(RequestIdFilter.MDC_KEY);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("internal_error",
                        "Erro interno. Identificador da requisição: " + (requestId == null ? "-" : requestId)));
    }

    static String eventName(DataAccessException e) {
        if (e instanceof DataIntegrityViolationException) {
            return "tx.constraint_violation";
        }
        Throwable root = e.getMostSpecificCause();
        String message = root.getMessage() == null ? "" : root.getMessage();
        if (message.contains("deadlock")) {
            return "tx.deadlock";
        }
        if (e instanceof PessimisticLockingFailureException || message.contains("lock timeout")) {
            return "tx.lock_timeout";
        }
        return "tx.error";
    }
}
