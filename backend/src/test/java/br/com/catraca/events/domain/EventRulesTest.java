package br.com.catraca.events.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigInteger;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import br.com.catraca.events.api.EventStatus;
import br.com.catraca.events.domain.EventRejectedException.Reason;

/** Regras de domínio de eventos com relógio fixo (TS-F02-001; CP-F02-01). */
class EventRulesTest {

    private static final Instant NOW = Instant.parse("2026-11-29T12:00:00Z");
    private static final EventRules RULES = new EventRules(Clock.fixed(NOW, ZoneOffset.UTC));
    private static final String FUTURE = NOW.plus(30, ChronoUnit.DAYS).toString();

    private static EventInput valid() {
        return new EventInput("Show", FUTURE, "Sala 1", 5, 10_000);
    }

    @Test
    @DisplayName("[TS-F02-001] entrada válida vira EventDetails com espaços das pontas removidos")
    void validInput() {
        EventDetails details = RULES.validate(new EventInput("  Show  ", FUTURE, " Sala 1 ", 5, 10_000L));
        assertThat(details).isEqualTo(new EventDetails("Show", Instant.parse(FUTURE), "Sala 1", 5, 10_000));
    }

    static Stream<Arguments> invalidInputs() {
        return Stream.of(
                Arguments.of("capacity 0", new EventInput("S", FUTURE, "L", 0, 100), "capacity"),
                Arguments.of("capacity -1", new EventInput("S", FUTURE, "L", -1, 100), "capacity"),
                Arguments.of("capacity 2.5", new EventInput("S", FUTURE, "L", 2.5, 100), "capacity"),
                Arguments.of("capacity \"5\"", new EventInput("S", FUTURE, "L", "5", 100), "capacity"),
                Arguments.of("capacity ausente", new EventInput("S", FUTURE, "L", null, 100), "capacity"),
                Arguments.of("capacity acima de int", new EventInput("S", FUTURE, "L", 3_000_000_000L, 100), "capacity"),
                Arguments.of("priceCents 0", new EventInput("S", FUTURE, "L", 5, 0), "priceCents"),
                Arguments.of("priceCents -100", new EventInput("S", FUTURE, "L", 5, -100), "priceCents"),
                Arguments.of("priceCents 10.5", new EventInput("S", FUTURE, "L", 5, 10.5), "priceCents"),
                Arguments.of("priceCents \"100\"", new EventInput("S", FUTURE, "L", 5, "100"), "priceCents"),
                Arguments.of("priceCents enorme", new EventInput("S", FUTURE, "L", 5, BigInteger.TEN.pow(30)), "priceCents"),
                Arguments.of("name ausente", new EventInput(null, FUTURE, "L", 5, 100), "name"),
                Arguments.of("name em branco", new EventInput("   ", FUTURE, "L", 5, 100), "name"),
                Arguments.of("name 121", new EventInput("n".repeat(121), FUTURE, "L", 5, 100), "name"),
                Arguments.of("name não texto", new EventInput(42, FUTURE, "L", 5, 100), "name"),
                Arguments.of("venue ausente", new EventInput("S", FUTURE, null, 5, 100), "venue"),
                Arguments.of("venue 201", new EventInput("S", FUTURE, "v".repeat(201), 5, 100), "venue"),
                Arguments.of("startsAt ausente", new EventInput("S", null, "L", 5, 100), "startsAt"),
                Arguments.of("startsAt \"amanhã\"", new EventInput("S", "amanhã", "L", 5, 100), "startsAt"),
                Arguments.of("startsAt sem fuso", new EventInput("S", "2026-12-29T12:00:00", "L", 5, 100), "startsAt"),
                Arguments.of("startsAt número", new EventInput("S", 1_800_000_000, "L", 5, 100), "startsAt"));
    }

    @ParameterizedTest(name = "[TS-F02-001][CT-F02-002] {0} -> campo {2} inválido")
    @MethodSource("invalidInputs")
    void invalidInputsAreRejected(String label, EventInput input, String field) {
        assertThatThrownBy(() -> RULES.validate(input))
                .isInstanceOfSatisfying(InvalidEventException.class, e -> assertThat(e.fields()).containsExactly(field));
    }

    @Test
    @DisplayName("[TS-F02-001] todos os campos inválidos são informados juntos")
    void allInvalidFieldsReported() {
        assertThatThrownBy(() -> RULES.validate(new EventInput(null, null, null, null, null)))
                .isInstanceOfSatisfying(InvalidEventException.class, e -> assertThat(e.fields())
                        .containsExactly("name", "startsAt", "venue", "capacity", "priceCents"));
    }

    @ParameterizedTest(name = "[CT-F02-003][R01] startsAt {0} -> rejeitado")
    @CsvSource({
            "2026-11-28T12:00:00Z",       // ontem
            "2026-11-29T11:59:00Z",       // um minuto atrás
            "2026-11-29T12:00:00Z",       // exatamente agora: precisa ser estritamente futuro
            "2026-11-29T09:00:00-03:00",  // agora, em outro fuso
    })
    void pastOrPresentDatesRejected(String startsAt) {
        assertThatThrownBy(() -> RULES.validate(new EventInput("S", startsAt, "L", 5, 100)))
                .isInstanceOfSatisfying(InvalidEventException.class,
                        e -> assertThat(e.fields()).containsExactly("startsAt"));
    }

    @ParameterizedTest(name = "[R01] startsAt {0} -> aceito como {1}")
    @CsvSource({
            "2026-11-29T12:00:01Z, 2026-11-29T12:00:01Z",
            "2026-12-29T20:00:00-03:00, 2026-12-29T23:00:00Z",
            "2026-12-29T20:00:00.123456789Z, 2026-12-29T20:00:00.123456Z",
    })
    void futureDatesAcceptedAndNormalizedToUtcMicros(String startsAt, String expected) {
        assertThat(RULES.validate(new EventInput("S", startsAt, "L", 1, 1)).startsAt()).isEqualTo(Instant.parse(expected));
    }

    @Test
    @DisplayName("[R01] limites aceitos: lotação 1, preço 1 centavo, nome 120 e local 200")
    void boundariesAccepted() {
        EventDetails d = RULES.validate(new EventInput("n".repeat(120), FUTURE, "v".repeat(200), 1, 1));
        assertThat(d.capacity()).isEqualTo(1);
        assertThat(d.priceCents()).isEqualTo(1);
        assertThat(RULES.validate(valid()).priceCents()).isEqualTo(10_000);
    }

    @ParameterizedTest(name = "[TS-F02-004][R03] lotação {0} com {1} ocupadas -> {2}")
    @CsvSource({ "8, 3, true", "3, 3, true", "2, 3, false", "1, 0, true", "6, 5, true" })
    void capacityNeverBelowOccupied(int capacity, int occupied, boolean allowed) {
        assertThat(EventRules.canChangeCapacity(capacity, occupied)).isEqualTo(allowed);
    }

    @ParameterizedTest(name = "[R05] {0}: lotação {1}, ocupadas {2} -> disponíveis {3}")
    @CsvSource({
            "PUBLISHED, 2, 0, 2",
            "PUBLISHED, 5, 3, 2",
            "PUBLISHED, 2, 2, 0",
            "PUBLISHED, 2, 3, 0",
            "DRAFT, 10, 0, 10",
            "CANCELLED, 10, 0, 0",
            "CANCELLED, 10, 4, 0",
    })
    void availableSeats(EventStatus status, int capacity, int occupied, int expected) {
        assertThat(EventRules.availableSeats(status, capacity, occupied)).isEqualTo(expected);
    }

    @Test
    @DisplayName("[B-F02-03] só rascunho é publicado; publicado = invalid_transition; cancelado = event_cancelled")
    void publicationTransitions() {
        assertThatCode(() -> EventRules.requirePublishable(EventStatus.DRAFT)).doesNotThrowAnyException();
        assertThatThrownBy(() -> EventRules.requirePublishable(EventStatus.PUBLISHED))
                .isInstanceOfSatisfying(EventRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.INVALID_TRANSITION));
        assertThatThrownBy(() -> EventRules.requirePublishable(EventStatus.CANCELLED))
                .isInstanceOfSatisfying(EventRejectedException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.EVENT_CANCELLED));
    }

    @Test
    @DisplayName("[INV-006] evento cancelado não é editado")
    void cancelledIsNotEditable() {
        assertThatCode(() -> EventRules.requireNotCancelled(EventStatus.DRAFT)).doesNotThrowAnyException();
        assertThatCode(() -> EventRules.requireNotCancelled(EventStatus.PUBLISHED)).doesNotThrowAnyException();
        assertThatThrownBy(() -> EventRules.requireNotCancelled(EventStatus.CANCELLED))
                .isInstanceOf(EventRejectedException.class);
    }
}
