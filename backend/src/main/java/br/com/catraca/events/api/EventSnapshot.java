package br.com.catraca.events.api;

import java.time.Instant;
import java.util.UUID;

/** Dados do evento lidos <strong>sob lock</strong> (contrato interno C-04; FND spec §19). */
public record EventSnapshot(UUID id, UUID organizerId, EventStatus status, int capacity, long priceCents,
        Instant startsAt) {
}
