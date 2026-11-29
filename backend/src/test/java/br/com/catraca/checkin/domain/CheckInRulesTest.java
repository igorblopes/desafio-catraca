package br.com.catraca.checkin.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import br.com.catraca.checkin.api.CheckInOutcome;
import br.com.catraca.checkin.api.CheckInResult;
import br.com.catraca.events.api.EventStatus;
import br.com.catraca.tickets.api.Channel;
import br.com.catraca.tickets.api.TicketStatus;
import br.com.catraca.tickets.api.TicketView;

/** Precedência R10 pura (TS-F05-001; AC-F05-002..008; CP-F05-01). */
class CheckInRulesTest {

    private static final UUID EVENT = UUID.randomUUID();
    private static final UUID OTHER_EVENT = UUID.randomUUID();

    enum Code { MISSING, OTHER_EVENT, THIS_EVENT }

    private static TicketView ticket(UUID eventId, TicketStatus status, boolean checkedIn) {
        return new TicketView(UUID.randomUUID(), "K7Q2M9XA", eventId, status, checkedIn, 10_000, Channel.STOREFRONT,
                UUID.randomUUID(), Instant.EPOCH);
    }

    private static Optional<TicketView> ticketFor(Code code, TicketStatus status, boolean checkedIn) {
        return switch (code) {
            case MISSING -> Optional.empty();
            case OTHER_EVENT -> Optional.of(ticket(OTHER_EVENT, status, checkedIn));
            case THIS_EVENT -> Optional.of(ticket(EVENT, status, checkedIn));
        };
    }

    /**
     * Oráculo independente do código de produção: a lista das condições na ordem da R10, e a
     * saída é a da primeira verdadeira.
     */
    private static CheckInOutcome expected(Code code, EventStatus event, TicketStatus status, boolean checkedIn) {
        List<CheckInOutcome> trueConditions = new ArrayList<>();
        if (code != Code.THIS_EVENT) {
            trueConditions.add(CheckInOutcome.INVALID_FOR_EVENT);
        }
        if (event == EventStatus.CANCELLED) {
            trueConditions.add(CheckInOutcome.EVENT_CANCELLED);
        }
        if (status != TicketStatus.CONFIRMED) {
            trueConditions.add(CheckInOutcome.NOT_CONFIRMED);
        }
        if (checkedIn) {
            trueConditions.add(CheckInOutcome.ALREADY_USED);
        }
        return trueConditions.isEmpty() ? CheckInOutcome.ENTRY_ALLOWED : trueConditions.getFirst();
    }

    /** Todas as combinações: 3 situações do código x 3 status de evento x 5 status x checkedIn. */
    static Stream<Arguments> allCombinations() {
        List<Arguments> rows = new ArrayList<>();
        for (Code code : Code.values()) {
            for (EventStatus event : EventStatus.values()) {
                for (TicketStatus status : TicketStatus.values()) {
                    for (boolean checkedIn : new boolean[] { false, true }) {
                        rows.add(Arguments.of(code, event, status, checkedIn));
                    }
                }
            }
        }
        return rows.stream();
    }

    @ParameterizedTest(name = "[TS-F05-001][CT-F05-007][R10] código {0}, evento {1}, ingresso {2}, checkedIn={3}")
    @MethodSource("allCombinations")
    void everyCombinationFollowsThePrecedence(Code code, EventStatus event, TicketStatus status, boolean checkedIn) {
        CheckInOutcome outcome = CheckInRules.decide(ticketFor(code, status, checkedIn), EVENT, event);
        assertThat(outcome).isEqualTo(expected(code, event, status, checkedIn));
    }

    @Test
    @DisplayName("[TS-F05-001] a tabela de combinações cobre as 4 condições em todas as combinações (90 linhas)")
    void tableIsComplete() {
        assertThat(allCombinations().count()).isEqualTo(3L * 3 * 5 * 2);
        EnumSet<CheckInOutcome> seen = EnumSet.noneOf(CheckInOutcome.class);
        allCombinations().forEach(a -> {
            Object[] v = a.get();
            seen.add(expected((Code) v[0], (EventStatus) v[1], (TicketStatus) v[2], (Boolean) v[3]));
        });
        assertThat(seen).containsExactlyInAnyOrder(CheckInOutcome.values());
    }

    /** Linhas explícitas da tabela de precedência da tarefa (etapa 8.29), com a mensagem literal. */
    @ParameterizedTest(name = "[TS-F05-001][R10] código {0}, cancelado={1}, {2}, checkedIn={3} -> \"{4}\"")
    @CsvSource(delimiter = '|', textBlock = """
            MISSING     | false | CONFIRMED | false | Ingresso inválido para este evento
            MISSING     | true  | CONFIRMED | false | Ingresso inválido para este evento
            OTHER_EVENT | true  | CONFIRMED | true  | Ingresso inválido para este evento
            OTHER_EVENT | false | CONFIRMED | false | Ingresso inválido para este evento
            THIS_EVENT  | true  | REFUNDED  | true  | Evento cancelado
            THIS_EVENT  | true  | PENDING   | false | Evento cancelado
            THIS_EVENT  | true  | CONFIRMED | true  | Evento cancelado
            THIS_EVENT  | false | DECLINED  | false | Ingresso não confirmado
            THIS_EVENT  | false | PENDING   | false | Ingresso não confirmado
            THIS_EVENT  | false | CANCELLED | false | Ingresso não confirmado
            THIS_EVENT  | false | REFUNDED  | true  | Ingresso não confirmado
            THIS_EVENT  | false | CONFIRMED | true  | Ingresso já utilizado
            THIS_EVENT  | false | CONFIRMED | false | Entrada liberada
            """)
    void taskTable(Code code, boolean cancelled, TicketStatus status, boolean checkedIn, String message) {
        CheckInOutcome outcome = CheckInRules.decide(ticketFor(code, status, checkedIn), EVENT,
                cancelled ? EventStatus.CANCELLED : EventStatus.PUBLISHED);
        assertThat(outcome.message()).isEqualTo(message);
    }

    @Test
    @DisplayName("[R10] mensagens literais do brief, com acentos e maiúsculas")
    void literalMessages() {
        assertThat(CheckInOutcome.INVALID_FOR_EVENT.message()).isEqualTo("Ingresso inválido para este evento");
        assertThat(CheckInOutcome.EVENT_CANCELLED.message()).isEqualTo("Evento cancelado");
        assertThat(CheckInOutcome.NOT_CONFIRMED.message()).isEqualTo("Ingresso não confirmado");
        assertThat(CheckInOutcome.ALREADY_USED.message()).isEqualTo("Ingresso já utilizado");
        assertThat(CheckInOutcome.ENTRY_ALLOWED.message()).isEqualTo("Entrada liberada");
        assertThat(CheckInOutcome.values()).extracting(Enum::ordinal).containsExactly(0, 1, 2, 3, 4);
    }

    @Test
    @DisplayName("[R10] resultado carrega a mensagem da saída e não identifica ingresso de outro evento")
    void resultCarriesTheMessage() {
        UUID id = UUID.randomUUID();
        assertThat(CheckInResult.of(CheckInOutcome.ENTRY_ALLOWED, id))
                .isEqualTo(new CheckInResult(CheckInOutcome.ENTRY_ALLOWED, "Entrada liberada", id));
        assertThat(CheckInResult.of(CheckInOutcome.INVALID_FOR_EVENT, id).ticketId()).isNull();
    }

    @ParameterizedTest(name = "[CT-F05-002] normaliza \"{0}\" para \"{1}\"")
    @CsvSource(delimiter = '|', textBlock = """
            K7Q2M9XA         | K7Q2M9XA
            ' k7q2m9xa '     | K7Q2M9XA
            '\tzzzzzzzz\n'   | ZZZZZZZZ
            """)
    void normalizesCode(String raw, String normalized) {
        assertThat(CheckInRules.normalizeCode(raw.translateEscapes())).contains(normalized);
    }

    @ParameterizedTest(name = "[TS-F05-004] código inválido: \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = { "   ", "123456789012345678901234567890123" })
    void rejectsBlankOrTooLongCode(String raw) {
        assertThat(CheckInRules.normalizeCode(raw)).isEmpty();
    }

    @Test
    @DisplayName("[TS-F05-004] código de 32 caracteres ainda é aceito")
    void acceptsCodeAtTheLimit() {
        assertThat(CheckInRules.normalizeCode("a".repeat(32))).contains("A".repeat(32));
    }
}
