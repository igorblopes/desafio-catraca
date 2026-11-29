package br.com.catraca.partnerapi.web;

import java.util.UUID;

import br.com.catraca.events.api.PublicEventView;
import br.com.catraca.tickets.api.TicketView;

/**
 * Corpos do contrato fixo (F04 spec §20), próprios deste adaptador: exatamente os campos do
 * contrato, sem envelope e com os nomes literais. Mudar um nome, acrescentar um campo ou trocar um
 * tipo aqui altera o contrato com os parceiros (RISK-007).
 */
final class PartnerDtos {

    private PartnerDtos() {
    }

    /**
     * Item de {@code GET /api/partner/events}. {@code startsAt} é ISO-8601 com deslocamento explícito
     * ({@code Z}, UTC), escrito aqui para não depender da configuração do serializador. Sem
     * {@code venue}: o contrato não tem o campo.
     */
    record PartnerEvent(UUID id, String name, String startsAt, long priceCents, int availableSeats) {

        static PartnerEvent of(PublicEventView e) {
            return new PartnerEvent(e.id(), e.name(), e.startsAt().toString(), e.priceCents(), e.availableSeats());
        }
    }

    /** Resposta 202 da compra: sempre {@code pending} (o gateway decide depois). */
    record PartnerPurchase(UUID ticketId, String code, String status) {

        static PartnerPurchase of(TicketView t) {
            return new PartnerPurchase(t.id(), t.code(), t.status().value());
        }
    }

    /** Resposta de {@code GET /api/partner/tickets/{ticketId}}; {@code status} é o literal do banco. */
    record PartnerTicket(UUID ticketId, String code, UUID eventId, String status, boolean checkedIn) {

        static PartnerTicket of(TicketView t) {
            return new PartnerTicket(t.id(), t.code(), t.eventId(), t.status().value(), t.checkedIn());
        }
    }

    /** Corpo de erro do contrato: {@code {"error": "<codigo>"}}, sem mensagem. */
    record PartnerError(String error) {
    }
}
