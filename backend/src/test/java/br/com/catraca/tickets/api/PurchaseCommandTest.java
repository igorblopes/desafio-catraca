package br.com.catraca.tickets.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PurchaseCommandTest {

    @Test
    @DisplayName("[SEC] toString nunca expõe o número completo do cartão nem o e-mail")
    void toStringMasksSensitiveData() {
        String card = "400000000000" + "0001";
        var storefront = PurchaseCommand.storefront(UUID.randomUUID(), UUID.randomUUID(), card);
        var partner = PurchaseCommand.partner(UUID.randomUUID(), UUID.randomUUID(), "comprador@example.com", card);
        assertThat(storefront.toString()).doesNotContain(card);
        assertThat(partner.toString()).doesNotContain(card).doesNotContain("comprador@example.com");
    }
}
