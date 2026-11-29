package br.com.catraca.identity.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.catraca.identity.domain.EmailAlreadyTakenException;
import br.com.catraca.identity.domain.InvalidRegistrationException;
import br.com.catraca.shared.error.ApiError;

/**
 * Erros das rotas de identidade no formato interno {@code {"error","message"}} (spec §20). Nenhum
 * detalhe do banco, do valor recebido ou da existência da conta aparece na resposta.
 */
@RestControllerAdvice(assignableTypes = AuthController.class)
class AuthErrorHandler {

    @ExceptionHandler(InvalidRegistrationException.class)
    ResponseEntity<ApiError> invalid(InvalidRegistrationException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ApiError("invalid_request",
                "Dados inválidos: " + String.join(", ", e.fields())
                        + ". Informe nome (até 100 caracteres), e-mail válido e senha com ao menos 8 caracteres."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(new ApiError("invalid_request", "Corpo da requisição inválido."));
    }

    @ExceptionHandler(EmailAlreadyTakenException.class)
    ResponseEntity<ApiError> taken(EmailAlreadyTakenException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ApiError("email_taken", "Este e-mail já está cadastrado."));
    }

    /** Mesma mensagem para senha errada e e-mail inexistente (AC-F01-003). */
    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ApiError> badCredentials(BadCredentialsException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new ApiError("invalid_credentials", "E-mail ou senha inválidos."));
    }
}
