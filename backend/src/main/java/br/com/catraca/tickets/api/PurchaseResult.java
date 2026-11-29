package br.com.catraca.tickets.api;

/**
 * Resultado de negócio de {@link PurchaseService#purchase} (F03 spec §12 e §19). Rejeições são
 * resultados, não exceções; falha técnica (banco, lock timeout) continua sendo exceção e vira 5xx
 * no adaptador. Precedência, igual nos dois canais: {@link InvalidRequest} → {@link EventNotAvailable}
 * → {@link SoldOut} → {@link Accepted}. Mapeamento HTTP previsto: 202 · 422 {@code invalid_request} ·
 * 404 {@code event_not_available} · 409 {@code sold_out}.
 *
 * <p>Congelado em {@code wave-3-done}: depois disso, só mudanças aditivas.
 */
public sealed interface PurchaseResult
        permits PurchaseResult.Accepted, PurchaseResult.InvalidRequest, PurchaseResult.EventNotAvailable,
        PurchaseResult.SoldOut {

    /** Ingresso criado {@code pending}, vaga ocupada e pagamento agendado, tudo no mesmo commit. */
    record Accepted(TicketView ticket) implements PurchaseResult {
    }

    /** Dado inválido; nada foi criado. {@code field}: {@code cardNumber}, {@code buyerEmail}, … */
    record InvalidRequest(String field) implements PurchaseResult {
    }

    /** Evento inexistente, em rascunho ou cancelado no instante da compra (lido sob lock). */
    record EventNotAvailable() implements PurchaseResult {
    }

    /** Ocupadas ({@code pending} + {@code confirmed}) já alcançaram a lotação (lido sob lock). */
    record SoldOut() implements PurchaseResult {
    }
}
