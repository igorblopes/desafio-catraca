package br.com.catraca.tickets.api;

/** Resultado do cancelamento em lote dos ingressos de um evento. */
public record CancelCounts(int pendingCancelled, int confirmedRefunded) {
}
