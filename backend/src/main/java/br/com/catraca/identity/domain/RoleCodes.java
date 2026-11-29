package br.com.catraca.identity.domain;

import java.util.Locale;

import br.com.catraca.identity.api.Role;

/** Tradução entre {@link Role} e o literal gravado em {@code users.role} e devolvido pela API. */
public final class RoleCodes {

    private RoleCodes() {
    }

    /** {@code PARTICIPANT} → {@code participant}; {@code ORGANIZER} → {@code organizer}. */
    public static String code(Role role) {
        return role.name().toLowerCase(Locale.ROOT);
    }

    /** Inverso de {@link #code(Role)}; recusa qualquer outro valor. */
    public static Role fromCode(String code) {
        return switch (code) {
            case "participant" -> Role.PARTICIPANT;
            case "organizer" -> Role.ORGANIZER;
            default -> throw new IllegalArgumentException("papel desconhecido em users.role");
        };
    }
}
