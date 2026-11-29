package br.com.catraca.tickets.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import br.com.catraca.tickets.api.TicketStatus;

class TicketTransitionsTest {

    /** As 20 células de architecture.md §15.3: destino do status, ou "-" quando ele não muda. */
    static Stream<Arguments> matrix() {
        return Stream.of(
                cell("pending", "APPROVAL", "confirmed"), cell("pending", "DECLINE", "declined"),
                cell("pending", "EVENT_CANCELLATION", "cancelled"), cell("pending", "CHECK_IN", "-"),
                cell("confirmed", "APPROVAL", "-"), cell("confirmed", "DECLINE", "-"),
                cell("confirmed", "EVENT_CANCELLATION", "refunded"), cell("confirmed", "CHECK_IN", "-"),
                cell("declined", "APPROVAL", "-"), cell("declined", "DECLINE", "-"),
                cell("declined", "EVENT_CANCELLATION", "-"), cell("declined", "CHECK_IN", "-"),
                cell("cancelled", "APPROVAL", "-"), cell("cancelled", "DECLINE", "-"),
                cell("cancelled", "EVENT_CANCELLATION", "-"), cell("cancelled", "CHECK_IN", "-"),
                cell("refunded", "APPROVAL", "-"), cell("refunded", "DECLINE", "-"),
                cell("refunded", "EVENT_CANCELLATION", "-"), cell("refunded", "CHECK_IN", "-"));
    }

    private static Arguments cell(String from, String trigger, String to) {
        return Arguments.of(TicketStatus.fromValue(from), TicketTrigger.valueOf(trigger), to);
    }

    @ParameterizedTest(name = "[TS-FND-002] {0} x {1} -> {2}")
    @MethodSource("matrix")
    void destination(TicketStatus from, TicketTrigger trigger, String expected) {
        assertThat(TicketTransitions.destination(from, trigger).map(TicketStatus::value).orElse("-"))
                .isEqualTo(expected);
    }

    @Test
    @DisplayName("[TS-FND-002] a matriz cobre as 20 células e o check-in só vale em confirmed")
    void coversEveryCell() {
        assertThat(matrix().count()).isEqualTo((long) TicketStatus.values().length * TicketTrigger.values().length);
        assertThat(Arrays.stream(TicketStatus.values()).filter(TicketTransitions::allowsCheckIn))
                .containsExactly(TicketStatus.CONFIRMED);
    }

    @Test
    @DisplayName("[TS-FND-002] status públicos são os cinco literais da API")
    void literals() {
        assertThat(Arrays.stream(TicketStatus.values()).map(TicketStatus::value))
                .containsExactly("pending", "confirmed", "declined", "cancelled", "refunded");
    }
}
