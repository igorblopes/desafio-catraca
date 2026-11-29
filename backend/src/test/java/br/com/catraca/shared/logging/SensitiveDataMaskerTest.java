package br.com.catraca.shared.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SensitiveDataMaskerTest {

    @ParameterizedTest(name = "[TS-FND-009] cartão mascarado: {0}")
    @ValueSource(strings = { "4000000000000001", "4000 0000 0000 0001", "4000-0000-0000-0001" })
    void masksCardNumbers(String card) {
        assertThat(SensitiveDataMasker.mask("cartao " + card + " recusado"))
                .isEqualTo("cartao ************0001 recusado");
    }

    @ParameterizedTest(name = "[TS-FND-009] segredo mascarado: {0}")
    @ValueSource(strings = {
            "X-Api-Key: segredo-123", "api_key=segredo-123", "password=segredo-123", "senha: segredo-123",
            "JSESSIONID=segredo-123", "X-XSRF-TOKEN: segredo-123", "{\"password\":\"segredo-123\"}" })
    void masksSecrets(String text) {
        assertThat(SensitiveDataMasker.mask(text)).doesNotContain("segredo-123").contains("***");
    }

    @Test
    @DisplayName("[TS-FND-009] identificadores comuns ficam intactos")
    void keepsOrdinaryText() {
        String text = "ticket.transition ticketId=3f2504e0-4f89-11d3-9a0c-0305e82c3301 from=pending to=confirmed";
        assertThat(SensitiveDataMasker.mask(text)).isEqualTo(text);
    }
}
