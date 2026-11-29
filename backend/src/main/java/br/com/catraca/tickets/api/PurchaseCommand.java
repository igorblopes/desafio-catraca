package br.com.catraca.tickets.api;

import java.util.UUID;

/**
 * Pedido de compra de <strong>um</strong> ingresso, igual para os dois canais (INV-013; F03 spec
 * §19). Congelado em {@code wave-3-done}: depois disso, só mudanças aditivas.
 *
 * <ul>
 *   <li>Vitrine: {@code channel = STOREFRONT}, {@code participantId} = ator da sessão (F01),
 *       {@code partnerId} e {@code buyerEmail} nulos.</li>
 *   <li>Parceiros (F04): {@code channel = PARTNER}, {@code partnerId} = parceiro autenticado pela
 *       chave, {@code buyerEmail} informado pelo parceiro, {@code participantId} nulo. A compra
 *       <strong>não</strong> é associada a conta de participante com o mesmo e-mail.</li>
 * </ul>
 *
 * <p>O preço nunca vem do comando: é lido do evento sob lock (INV-008). {@link #toString()} não
 * expõe o número do cartão.
 */
public record PurchaseCommand(UUID eventId, Channel channel, UUID participantId, UUID partnerId, String buyerEmail,
        String cardNumber) {

    public static PurchaseCommand storefront(UUID eventId, UUID participantId, String cardNumber) {
        return new PurchaseCommand(eventId, Channel.STOREFRONT, participantId, null, null, cardNumber);
    }

    public static PurchaseCommand partner(UUID eventId, UUID partnerId, String buyerEmail, String cardNumber) {
        return new PurchaseCommand(eventId, Channel.PARTNER, null, partnerId, buyerEmail, cardNumber);
    }

    @Override
    public String toString() {
        return "PurchaseCommand[eventId=" + eventId + ", channel=" + channel + ", participantId=" + participantId
                + ", partnerId=" + partnerId + ", buyerEmail=" + (buyerEmail == null ? null : "***")
                + ", cardNumber=***]";
    }
}
