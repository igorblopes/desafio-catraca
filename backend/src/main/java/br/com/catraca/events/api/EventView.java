package br.com.catraca.events.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Representação privada do evento, entregue só ao organizador dono (CAP-F02-003, CAP-F02-004;
 * F02 spec §19). {@code priceCents} é o preço <strong>vigente</strong>: o preço histórico de
 * cada compra é copiado para o ingresso pela F03 (INV-008).
 */
public record EventView(UUID id, UUID organizerId, String name, Instant startsAt, String venue, int capacity,
        long priceCents, EventStatus status) {
}
