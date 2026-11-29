package br.com.catraca.events.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Projeção pública de um evento publicado e não cancelado (CAP-F02-001; F02 spec §19). Mesmos
 * campos que a API de parceiros expõe (F04 spec §20), sem dono, lotação nem status. Evento
 * esgotado continua listado com {@code availableSeats = 0} (DIV-03).
 */
public record PublicEventView(UUID id, String name, Instant startsAt, String venue, long priceCents,
        int availableSeats) {
}
