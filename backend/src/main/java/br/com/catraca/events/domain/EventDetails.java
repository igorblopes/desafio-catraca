package br.com.catraca.events.domain;

import java.time.Instant;

/**
 * Dados editáveis de um evento, já validados por {@link EventRules#validate}. Dono, status e id
 * nunca fazem parte desta entrada: o servidor os determina.
 */
public record EventDetails(String name, Instant startsAt, String venue, int capacity, long priceCents) {
}
