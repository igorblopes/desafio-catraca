package br.com.catraca.events.api;

import java.util.UUID;

/**
 * Única passagem de um evento para {@code cancelled} (FND spec §14, B-FND-07). Usada apenas pelo
 * módulo {@code cancellation} (F06), com {@link EventLocks#lockForUpdate} já obtido na mesma
 * transação.
 */
public interface EventCancellation {

    /**
     * @return {@code true} se o evento passou de {@code published} para {@code cancelled};
     *         {@code false} em qualquer outro estado (nada sai de {@code cancelled}).
     * @throws IllegalStateException sem transação ativa
     */
    boolean markCancelled(UUID eventId);
}
