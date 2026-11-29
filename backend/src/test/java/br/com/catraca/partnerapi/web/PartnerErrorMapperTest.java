package br.com.catraca.partnerapi.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.ResponseEntity;

import br.com.catraca.partnerapi.web.PartnerDtos.PartnerError;
import br.com.catraca.partnerapi.web.PartnerDtos.PartnerPurchase;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.PurchaseResult;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;

/** Tabela única de tradução da API de parceiros (F04 spec §19, §20; TS-F04-001). */
class PartnerErrorMapperTest {

    @Test
    @DisplayName("[TS-F04-001] PurchaseResult → 202, 422 invalid_request, 404 event_not_available, 409 sold_out")
    void purchaseResults() {
        TicketView ticket = new TicketView(UUID.randomUUID(), "K7Q2M9XA", UUID.randomUUID(), TicketStatus.PENDING,
                false, 10_000, Channel.PARTNER, null, Instant.now());

        ResponseEntity<?> accepted = PartnerErrorMapper.toResponse(new PurchaseResult.Accepted(ticket));
        assertThat(accepted.getStatusCode().value()).isEqualTo(202);
        assertThat(accepted.getBody()).isEqualTo(new PartnerPurchase(ticket.id(), "K7Q2M9XA", "pending"));

        assertError(PartnerErrorMapper.toResponse(new PurchaseResult.InvalidRequest("cardNumber")), 422,
                "invalid_request");
        assertError(PartnerErrorMapper.toResponse(new PurchaseResult.EventNotAvailable()), 404, "event_not_available");
        assertError(PartnerErrorMapper.toResponse(new PurchaseResult.SoldOut()), 409, "sold_out");
        assertError(PartnerErrorMapper.ticketNotFound(), 404, "ticket_not_found");
    }

    @Test
    @DisplayName("[F04 spec §17] falha técnica (banco, lock timeout, inesperada) = 500 internal_error, nunca resultado de negócio")
    void technicalFailures() {
        PartnerErrorMapper mapper = new PartnerErrorMapper();
        assertError(mapper.technical(new CannotAcquireLockException("lock timeout")), 500, "internal_error");
        assertError(mapper.technical(new DataAccessResourceFailureException("db down")), 500, "internal_error");
        assertError(mapper.technical(new IllegalStateException("bug")), 500, "internal_error");
    }

    private static void assertError(ResponseEntity<?> response, int status, String code) {
        assertThat(response.getStatusCode().value()).isEqualTo(status);
        assertThat(response.getBody()).isEqualTo(new PartnerError(code));
    }
}
