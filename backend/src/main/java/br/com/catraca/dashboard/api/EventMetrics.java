package br.com.catraca.dashboard.api;

/**
 * Os seis indicadores de um evento (R12; F07 spec §4 e §19), lidos de um único snapshot.
 *
 * <ul>
 *   <li>{@code confirmed}: ingressos {@code confirmed} (inclui os que já fizeram check-in).</li>
 *   <li>{@code pending}: ingressos {@code pending} (ocupam vaga, não geram receita).</li>
 *   <li>{@code checkIns}: ingressos {@code confirmed} com {@code checked_in}; um {@code refunded}
 *       que guarda o check-in como histórico não conta.</li>
 *   <li>{@code availableSeats}: lotação − (pendentes + confirmados); 0 se o evento está cancelado
 *       (mesma regra R05 da vitrine e da API).</li>
 *   <li>{@code revenueCents}: soma do preço histórico ({@code tickets.price_cents}) dos
 *       {@code confirmed}, em centavos; nunca o preço atual do evento.</li>
 *   <li>{@code refunded}: ingressos {@code refunded} ({@code cancelled} e {@code declined} não).</li>
 * </ul>
 */
public record EventMetrics(int confirmed, int pending, int checkIns, int availableSeats, long revenueCents,
        int refunded) {
}
