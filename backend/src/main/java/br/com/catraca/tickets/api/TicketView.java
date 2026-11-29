package br.com.catraca.tickets.api;

import java.time.Instant;
import java.util.UUID;

/** Visão de leitura de um ingresso (C-09). {@code participantId} é nulo em vendas por parceiro. */
public record TicketView(UUID id, String code, UUID eventId, TicketStatus status, boolean checkedIn,
        long priceCents, Channel channel, UUID participantId, Instant createdAt) {
}
