package br.com.catraca.payments.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.time.Duration;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DelayRangeTest {

    @Test
    @DisplayName("[CT-F03-011] faixas oficiais: 2s..4s e 30s..40s")
    void parsesOfficialRanges() {
        assertThat(DelayRange.parse("2s..4s")).isEqualTo(new DelayRange(Duration.ofSeconds(2), Duration.ofSeconds(4)));
        assertThat(DelayRange.parse("30s..40s"))
                .isEqualTo(new DelayRange(Duration.ofSeconds(30), Duration.ofSeconds(40)));
        assertThat(DelayRange.parse(" 100ms .. 300ms "))
                .isEqualTo(new DelayRange(Duration.ofMillis(100), Duration.ofMillis(300)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "2s", "4s..2s", "-1s..2s", "2m..3m", "2s..x", "1.5s..2s" })
    void rejectsInvalidRanges(String text) {
        assertThatIllegalArgumentException().isThrownBy(() -> DelayRange.parse(text));
    }

    @Test
    @DisplayName("sorteio fica dentro da faixa e cobre os dois extremos ao longo de muitas amostras")
    void samplesWithinRange() {
        DelayRange range = DelayRange.parse("2s..4s");
        SplittableRandom random = new SplittableRandom(42);
        long min = Long.MAX_VALUE;
        long max = Long.MIN_VALUE;
        for (int i = 0; i < 20_000; i++) {
            Duration d = range.sample(random);
            assertThat(range.within(d)).isTrue();
            min = Math.min(min, d.toMillis());
            max = Math.max(max, d.toMillis());
        }
        assertThat(min).isLessThan(2_050);
        assertThat(max).isGreaterThan(3_950);
    }

    @Test
    void sameSeedSameSequence() {
        DelayRange range = DelayRange.parse("30s..40s");
        SplittableRandom a = new SplittableRandom(7);
        SplittableRandom b = new SplittableRandom(7);
        for (int i = 0; i < 100; i++) {
            assertThat(range.sample(a)).isEqualTo(range.sample(b));
        }
    }
}
