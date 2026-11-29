package br.com.catraca.events.domain;

/**
 * Entrada bruta de criação e edição, antes da validação. Os campos chegam com o tipo recebido no
 * JSON ({@code Object}) para que número fracionário, texto no lugar de número e data malformada
 * sejam rejeitados em vez de convertidos em silêncio (CT-F02-002).
 */
public record EventInput(Object name, Object startsAt, Object venue, Object capacity, Object priceCents) {
}
