package br.com.catraca.partnerapi.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import br.com.catraca.partnerapi.web.PartnerDtos.PartnerError;
import br.com.catraca.partnerapi.web.PartnerDtos.PartnerPurchase;
import br.com.catraca.tickets.api.PurchaseResult;

/**
 * Único ponto que traduz resultados e falhas da API de parceiros para status e códigos literais do
 * contrato (F04 spec §19, §20): 422 {@code invalid_request}, 404 {@code event_not_available},
 * 409 {@code sold_out}, 404 {@code ticket_not_found} e, fora do contrato fixo, 500
 * {@code internal_error} (spec §17). O 401 {@code unauthorized} é escrito pela cadeia de segurança
 * da F01, antes de qualquer validação.
 *
 * <p>Vale só para {@link PartnerApiController} ({@code assignableTypes}) e tem precedência sobre o
 * {@code DataErrorHandler} global, cujo corpo tem {@code message}: nada aqui muda o tratamento das
 * rotas internas (parallel-wave-04 §8).
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = PartnerApiController.class)
class PartnerErrorMapper {

    private static final Logger log = LoggerFactory.getLogger(PartnerErrorMapper.class);

    static ResponseEntity<?> toResponse(PurchaseResult result) {
        return switch (result) {
            case PurchaseResult.Accepted accepted -> ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(PartnerPurchase.of(accepted.ticket()));
            case PurchaseResult.InvalidRequest invalid -> invalidRequest();
            case PurchaseResult.EventNotAvailable none -> error(HttpStatus.NOT_FOUND, "event_not_available");
            case PurchaseResult.SoldOut soldOut -> error(HttpStatus.CONFLICT, "sold_out");
        };
    }

    static ResponseEntity<PartnerError> invalidRequest() {
        return error(HttpStatus.UNPROCESSABLE_CONTENT, "invalid_request");
    }

    static ResponseEntity<PartnerError> ticketNotFound() {
        return error(HttpStatus.NOT_FOUND, "ticket_not_found");
    }

    /** JSON malformado, corpo que não é objeto. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<PartnerError> unreadable(HttpMessageNotReadableException e) {
        return invalidRequest();
    }

    /** {@code Content-Type} ausente ou não JSON (spec §17). */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<PartnerError> unsupported(HttpMediaTypeNotSupportedException e) {
        return invalidRequest();
    }

    /**
     * Falha técnica (banco, lock timeout, erro inesperado): 500 genérico, sem detalhe interno.
     * Nunca vira resultado de negócio: a transação da compra já foi desfeita pelo serviço.
     */
    @ExceptionHandler(RuntimeException.class)
    ResponseEntity<PartnerError> technical(RuntimeException e) {
        log.error("partner.error type={}", e.getClass().getSimpleName(), e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error");
    }

    private static ResponseEntity<PartnerError> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).body(new PartnerError(code));
    }
}
