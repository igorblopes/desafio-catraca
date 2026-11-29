package br.com.catraca.shared.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTest {

    @Test
    @DisplayName("[TS-FND-007][CT-FND-006] 10000 + 10000 + 15000 = 35000 = R$ 350,00")
    void sumsExactly() {
        Money total = Money.ZERO.plus(Money.ofCents(10_000)).plus(Money.ofCents(10_000)).plus(Money.ofCents(15_000));
        assertThat(total.cents()).isEqualTo(35_000);
        assertThat(total.format()).isEqualTo("R$ 350,00");
    }

    @ParameterizedTest(name = "[TS-FND-007] {0} centavos = {1}")
    @CsvSource(delimiter = '|', value = {
            "0|R$ 0,00", "5|R$ 0,05", "1000|R$ 10,00", "123456|R$ 1.234,56", "100000000|R$ 1.000.000,00" })
    void formatsInReais(long cents, String expected) {
        assertThat(Money.ofCents(cents).format()).isEqualTo(expected);
    }

    @Test
    @DisplayName("[TS-FND-007] valor negativo e estouro são erro")
    void rejectsNegativeAndOverflow() {
        assertThatThrownBy(() -> Money.ofCents(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Money.ofCents(Long.MAX_VALUE).plus(Money.ofCents(1)))
                .isInstanceOf(ArithmeticException.class);
    }
}
