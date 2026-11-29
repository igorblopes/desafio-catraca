package br.com.catraca.tickets.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CrockfordTicketCodeGeneratorTest {

    @Test
    @DisplayName("[TS-FND-002] códigos têm 8 caracteres Crockford maiúsculos, sem I, L, O e U")
    void format() {
        var generator = new CrockfordTicketCodeGenerator();
        assertThat(Stream.generate(generator::next).limit(500))
                .allMatch(code -> code.matches("[0-9A-HJKMNP-TV-Z]{8}"))
                .doesNotHaveDuplicates();
    }
}
