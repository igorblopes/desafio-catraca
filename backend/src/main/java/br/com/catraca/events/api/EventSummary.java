package br.com.catraca.events.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Identificação mínima de um evento em qualquer status (F03, aditivo): usada para mostrar o nome
 * do evento junto aos ingressos do participante ("Meus ingressos"), inclusive de eventos que deixam
 * de ser públicos (cancelados, na F06). Sem dono, lotação nem preço.
 */
public record EventSummary(UUID id, String name, Instant startsAt, EventStatus status) {
}
