package br.com.catraca.payments.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import br.com.catraca.tickets.api.spi.PaymentOutcome;

class SimulatedCardPolicyTest {

    private static String card(String last4) {
        return "400000000000" + last4;
    }

    private final SimulatedCardPolicy official = new SimulatedCardPolicy("simulated", "2s..4s", "30s..40s", "1");

    @Test
    @DisplayName("[CT-F03-011] padrão oficial: rápido em 2–4 s, lento em 30–40 s; nunca o cartão completo na decisão")
    void officialDelays() {
        for (int i = 0; i < 200; i++) {
            var fast = official.evaluate(card("0001"));
            var slow = official.evaluate(card("0004"));
            assertThat(fast.delay()).isBetween(Duration.ofSeconds(2), Duration.ofSeconds(4));
            assertThat(slow.delay()).isBetween(Duration.ofSeconds(30), Duration.ofSeconds(40));
            assertThat(fast.outcome()).isEqualTo(PaymentOutcome.APPROVED);
            assertThat(slow.outcome()).isEqualTo(PaymentOutcome.DECLINED);
            assertThat(fast.last4()).isEqualTo("0001");
            assertThat(fast.toString()).doesNotContain(card("0001"));
        }
    }

    @Test
    void invalidCardIsInvalidDecision() {
        assertThat(official.evaluate("123").valid()).isFalse();
        assertThat(official.evaluate(null).valid()).isFalse();
    }

    @Test
    void onlySimulatedModeIsSupported() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new SimulatedCardPolicy("real", "2s..4s", "30s..40s", ""));
    }
}
