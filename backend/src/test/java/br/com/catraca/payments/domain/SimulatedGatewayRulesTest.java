package br.com.catraca.payments.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import br.com.catraca.payments.domain.SimulatedGatewayRules.Speed;
import br.com.catraca.tickets.api.spi.PaymentOutcome;

/** CP-F03-01: tabela de finais do gateway simulado (spec §8). Nomes sem número de cartão completo. */
class SimulatedGatewayRulesTest {

    private static String card(String last4) {
        return "400000000000" + last4;
    }

    @ParameterizedTest(name = "[CT-F03-006..010] final {0} -> {1}/{2}")
    @CsvSource({
            "0001, APPROVED, FAST",
            "0002, DECLINED, FAST",
            "0003, APPROVED, SLOW",
            "0004, DECLINED, SLOW",
            "0000, DECLINED, FAST",
            "0005, DECLINED, FAST",
            "0099, DECLINED, FAST",
            "1001, DECLINED, FAST",
            "9999, DECLINED, FAST" })
    void classifiesByLastFourDigits(String last4, PaymentOutcome outcome, Speed speed) {
        var rule = SimulatedGatewayRules.classify(card(last4));
        assertThat(rule).isPresent();
        assertThat(rule.get().outcome()).isEqualTo(outcome);
        assertThat(rule.get().speed()).isEqualTo(speed);
        assertThat(SimulatedGatewayRules.last4(card(last4))).isEqualTo(last4);
    }

    @ParameterizedTest(name = "[CT-F03-005] inválido: comprimento {0}")
    @ValueSource(ints = { 0, 1, 15, 17, 19 })
    void rejectsWrongLength(int length) {
        String value = "4".repeat(Math.max(0, length - 1)) + (length > 0 ? "1" : "");
        assertThat(SimulatedGatewayRules.isValid(value)).isFalse();
        assertThat(SimulatedGatewayRules.classify(value)).isEmpty();
    }

    @ParameterizedTest(name = "[CT-F03-005] inválido: caso {index}")
    @ValueSource(strings = { "4000 0000 0000 0001", "4000-0000-0000-0001", "40000000000O0001", "+400000000000001",
            " 400000000000001", "４０００000000000001" })
    void rejectsNonDigits(String value) {
        assertThat(SimulatedGatewayRules.isValid(value)).isFalse();
        assertThat(SimulatedGatewayRules.classify(value)).isEmpty();
    }

    @Test
    @DisplayName("[CT-F03-005] nulo é inválido")
    void rejectsNull() {
        assertThat(SimulatedGatewayRules.isValid(null)).isFalse();
        assertThat(SimulatedGatewayRules.classify(null)).isEmpty();
    }
}
