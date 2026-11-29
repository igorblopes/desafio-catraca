package br.com.catraca.events.api.spi;

import java.util.UUID;

/**
 * Porta declarada por {@code events} e implementada por {@code tickets} (C-05; INV-001..003).
 *
 * <p>Vagas ocupadas = ingressos {@code pending} + {@code confirmed} (R05). Para decidir sobre
 * lotação, chame <strong>depois</strong> de obter o lock do evento na mesma transação.
 */
public interface OccupancyQuery {

    int countOccupied(UUID eventId);
}
