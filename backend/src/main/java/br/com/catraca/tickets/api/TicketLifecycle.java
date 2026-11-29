package br.com.catraca.tickets.api;

import java.util.UUID;

/**
 * <strong>Única porta de escrita</strong> de ingressos (C-10; ADR-006; FND spec §19).
 *
 * <p>Todos os métodos participam da transação do chamador e exigem que ela esteja ativa
 * ({@link IllegalStateException} caso contrário), com o lock do evento já obtido: exclusivo para
 * criar e cancelar, compartilhado para aplicar pagamento e check-in. Transição não permitida
 * afeta zero linhas e devolve {@code false}: duplicados e respostas tardias não reativam nada.
 */
public interface TicketLifecycle {

    /** Cria um ingresso {@code pending} com código único. */
    TicketView createPending(NewTicket ticket);

    /** {@code pending -> confirmed}. */
    boolean confirm(UUID ticketId);

    /** {@code pending -> declined}. */
    boolean decline(UUID ticketId);

    /** {@code pending -> cancelled} e {@code confirmed -> refunded}, numa única instrução. */
    CancelCounts cancelAllForEvent(UUID eventId);

    /** Marca o check-in de um ingresso {@code confirmed} ainda não usado; não altera o status. */
    boolean markCheckedIn(UUID ticketId);
}
