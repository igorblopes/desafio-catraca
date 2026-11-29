package br.com.catraca.tickets.api;

import java.util.UUID;

/**
 * Dados de um ingresso a criar. Na vitrine informa-se {@code participantId}; na API de parceiros,
 * {@code partnerId} e {@code buyerEmail}. {@code priceCents} é o preço vigente lido sob lock e
 * nunca muda depois (INV-008).
 */
public record NewTicket(UUID eventId, Channel channel, UUID participantId, UUID partnerId, String buyerEmail,
        long priceCents) {
}
