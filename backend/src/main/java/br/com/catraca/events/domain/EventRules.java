package br.com.catraca.events.domain;

import java.math.BigInteger;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import br.com.catraca.events.api.EventStatus;

/**
 * Regras de domínio de eventos (TASK-F02-002; R01, R03, R05, INV-001, INV-006). Sem estado e sem
 * banco: "agora" vem do {@link Clock} injetado, então os testes são determinísticos.
 */
public final class EventRules {

    public static final int NAME_MAX = 120;
    public static final int VENUE_MAX = 200;

    private final Clock clock;

    public EventRules(Clock clock) {
        this.clock = clock;
    }

    /**
     * Valida criação e edição (B-F02-01, B-F02-02). Lista todos os campos inválidos de uma vez.
     *
     * <ul>
     *   <li>{@code name}: texto, 1–120 caracteres depois de remover espaços das pontas;</li>
     *   <li>{@code venue}: texto, 1–200 caracteres idem;</li>
     *   <li>{@code startsAt}: texto ISO-8601 com fuso (ex.: {@code 2026-12-31T20:00:00Z}),
     *       estritamente depois de agora;</li>
     *   <li>{@code capacity}: número inteiro do JSON, maior ou igual a 1 (sem {@code 2.5} nem
     *       {@code "5"});</li>
     *   <li>{@code priceCents}: número inteiro do JSON, maior que 0, em centavos.</li>
     * </ul>
     *
     * @throws InvalidEventException com os nomes dos campos inválidos
     */
    public EventDetails validate(EventInput input) {
        List<String> invalid = new ArrayList<>();
        String name = text(input.name(), NAME_MAX);
        if (name == null) {
            invalid.add("name");
        }
        Instant startsAt = futureInstant(input.startsAt());
        if (startsAt == null) {
            invalid.add("startsAt");
        }
        String venue = text(input.venue(), VENUE_MAX);
        if (venue == null) {
            invalid.add("venue");
        }
        Long capacity = integer(input.capacity());
        if (capacity == null || capacity < 1 || capacity > Integer.MAX_VALUE) {
            invalid.add("capacity");
        }
        Long priceCents = integer(input.priceCents());
        if (priceCents == null || priceCents <= 0) {
            invalid.add("priceCents");
        }
        if (!invalid.isEmpty()) {
            throw new InvalidEventException(invalid);
        }
        return new EventDetails(name, startsAt, venue, capacity.intValue(), priceCents);
    }

    /** Só rascunho é publicado; cancelado é terminal (INV-006); publicar de novo é transição inválida. */
    public static void requirePublishable(EventStatus status) {
        requireNotCancelled(status);
        if (status != EventStatus.DRAFT) {
            throw new EventRejectedException(EventRejectedException.Reason.INVALID_TRANSITION);
        }
    }

    /** Evento cancelado não é editado (INV-006, R11). */
    public static void requireNotCancelled(EventStatus status) {
        if (status == EventStatus.CANCELLED) {
            throw new EventRejectedException(EventRejectedException.Reason.EVENT_CANCELLED);
        }
    }

    /** A lotação nunca fica abaixo das vagas ocupadas (R03, INV-001). Igual é permitido. */
    public static boolean canChangeCapacity(int newCapacity, int occupied) {
        return newCapacity >= occupied;
    }

    /** Vagas disponíveis (R05): {@code max(0, capacity - ocupadas)}; cancelado tem 0. */
    public static int availableSeats(EventStatus status, int capacity, int occupied) {
        if (status == EventStatus.CANCELLED) {
            return 0;
        }
        return Math.max(0, capacity - occupied);
    }

    private static String text(Object value, int max) {
        if (!(value instanceof String s)) {
            return null;
        }
        String trimmed = s.strip();
        return trimmed.isEmpty() || trimmed.length() > max ? null : trimmed;
    }

    private Instant futureInstant(Object value) {
        if (!(value instanceof String s)) {
            return null;
        }
        Instant parsed;
        try {
            parsed = OffsetDateTime.parse(s.strip()).toInstant();
        } catch (DateTimeParseException e) {
            return null;
        }
        // Mesma precisão do timestamptz do PostgreSQL: o valor lido depois é igual ao gravado.
        parsed = parsed.truncatedTo(ChronoUnit.MICROS);
        return parsed.isAfter(clock.instant()) ? parsed : null;
    }

    /** Inteiro do JSON (Integer, Long ou BigInteger que caiba em long); fração e texto são inválidos. */
    private static Long integer(Object value) {
        return switch (value) {
            case Integer i -> i.longValue();
            case Long l -> l;
            case BigInteger b when b.bitLength() < 64 -> b.longValue();
            case null, default -> null;
        };
    }
}
