/**
 * Módulo {@code cancellation}: cancelamento de evento e transição em lote dos ingressos
 *
 * <p>Feature dona: F06. Pode depender de: events, tickets, identity, shared.
 *
 * <p>Subpacotes: {@code api} (EventCancellationService, CancellationResult), {@code domain}
 * (elegibilidade), {@code application} (transação única T-11) e {@code web} (rota da spec §20).
 * Detalhes: docs/architecture.md §10 e docs/development/conventions.md §5.
 */
package br.com.catraca.cancellation;
