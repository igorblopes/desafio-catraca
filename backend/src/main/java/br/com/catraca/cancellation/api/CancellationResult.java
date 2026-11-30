package br.com.catraca.cancellation.api;

import java.util.Objects;

import br.com.catraca.events.api.EventStatus;

/**
 * Resultado de {@link EventCancellationService#cancel} para um evento do próprio organizador
 * (F06 spec §19). Evento inexistente ou de outro organizador não tem resultado (vazio = 404).
 */
public sealed interface CancellationResult permits CancellationResult.Cancelled, CancellationResult.NotCancellable {

    /**
     * O evento passou de {@code published} para {@code cancelled} nesta chamada, no mesmo commit
     * das transições dos ingressos.
     *
     * @param pendingCancelled ingressos {@code pending -> cancelled}
     * @param confirmedRefunded ingressos {@code confirmed -> refunded}
     */
    record Cancelled(int pendingCancelled, int confirmedRefunded) implements CancellationResult {

        public Cancelled {
            if (pendingCancelled < 0 || confirmedRefunded < 0) {
                throw new IllegalArgumentException("contagens não podem ser negativas");
            }
        }
    }

    /** O evento não estava publicado (rascunho ou já cancelado): nada foi alterado. */
    record NotCancellable(EventStatus current) implements CancellationResult {

        public NotCancellable {
            Objects.requireNonNull(current, "current");
        }
    }
}
