package br.com.catraca.tickets.api;

/**
 * Operação única de compra (CAP-F03-001; INV-013): a vitrine e a API de parceiros (F04) chamam
 * este método, que abre a própria transação (T-01): {@code EventLocks.lockForUpdate} → status →
 * {@code OccupancyQuery.countOccupied} → {@code TicketLifecycle.createPending} (preço lido sob o
 * lock) → {@code PaymentScheduler.schedule} → commit. Nenhuma espera pelo gateway acontece aqui.
 *
 * <p>Não deve ser chamado com uma transação já ativa: o resultado {@code Accepted} só é devolvido
 * depois do commit. Congelado em {@code wave-3-done}.
 */
public interface PurchaseService {

    PurchaseResult purchase(PurchaseCommand command);
}
