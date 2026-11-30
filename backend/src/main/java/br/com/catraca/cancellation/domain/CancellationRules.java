package br.com.catraca.cancellation.domain;

import java.util.Objects;

import br.com.catraca.events.api.EventStatus;

/**
 * Elegibilidade do cancelamento (R11; AC-F06-009; INV-004). Só evento {@code published} pode ser
 * cancelado: rascunho fica fora do escopo (OPEN-P-06) e {@code cancelled} é terminal (nada sai
 * dele, inclusive outro cancelamento).
 */
public final class CancellationRules {

    private CancellationRules() {
    }

    public static boolean isCancellable(EventStatus status) {
        return Objects.requireNonNull(status, "status") == EventStatus.PUBLISHED;
    }
}
