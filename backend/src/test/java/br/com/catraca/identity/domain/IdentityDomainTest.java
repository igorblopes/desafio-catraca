package br.com.catraca.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import br.com.catraca.identity.api.Role;

/** Regras puras de identidade: validação do cadastro, e-mail, papéis e hash da chave (B-F01-01, B-F01-06). */
class IdentityDomainTest {

    @Test
    @DisplayName("[B-F01-01] cadastro válido normaliza e-mail e nome")
    void validRegistrationIsNormalized() {
        Registration r = Registration.of("  Ana  ", "  Ana@Example.COM ", "12345678");
        assertThat(r.name()).isEqualTo("Ana");
        assertThat(r.email()).isEqualTo("ana@example.com");
        assertThat(r.password()).isEqualTo("12345678");
        assertThat(r.toString()).doesNotContain("12345678").doesNotContain("ana@example.com");
    }

    @Test
    @DisplayName("[B-F01-01] campos ausentes ou inválidos são listados, sem os valores")
    void invalidFieldsAreReported() {
        assertThatThrownBy(() -> Registration.of(null, null, null))
                .isInstanceOfSatisfying(InvalidRegistrationException.class,
                        e -> assertThat(e.fields()).containsExactly("name", "email", "password"));
        assertThatThrownBy(() -> Registration.of("N".repeat(101), "a@b.co", "segredo-123"))
                .isInstanceOfSatisfying(InvalidRegistrationException.class,
                        e -> assertThat(e.fields()).containsExactly("name"));
        assertThatThrownBy(() -> Registration.of("N", "a@b.co", "1234567"))
                .isInstanceOfSatisfying(InvalidRegistrationException.class, e -> {
                    assertThat(e.fields()).containsExactly("password");
                    assertThat(e.getMessage()).doesNotContain("1234567");
                });
        assertThatThrownBy(() -> Registration.of("N", "a@b.co", "é".repeat(37)))
                .isInstanceOf(InvalidRegistrationException.class);
    }

    @Test
    @DisplayName("[B-F01-01] limites aceitos: nome com 100 caracteres e senha com 8")
    void boundariesAreAccepted() {
        assertThat(Registration.of("N".repeat(100), "a@b.co", "12345678").name()).hasSize(100);
    }

    @ParameterizedTest(name = "[B-F01-01] e-mail inválido: \"{0}\"")
    @ValueSource(strings = { "", "sem-arroba", "a@b", "a b@c.d", "a@@b.c", "@b.c" })
    void invalidEmails(String email) {
        assertThat(EmailAddress.isValid(EmailAddress.normalize(email))).isFalse();
    }

    @Test
    @DisplayName("[B-F01-01] e-mail longo demais é inválido")
    void tooLongEmail() {
        assertThat(EmailAddress.isValid("a".repeat(250) + "@b.co")).isFalse();
        assertThat(EmailAddress.isValid(null)).isFalse();
    }

    @Test
    @DisplayName("[AC-F01-005] papéis: só participant e organizer existem")
    void roleCodes() {
        assertThat(RoleCodes.code(Role.PARTICIPANT)).isEqualTo("participant");
        assertThat(RoleCodes.code(Role.ORGANIZER)).isEqualTo("organizer");
        assertThat(RoleCodes.fromCode("organizer")).isEqualTo(Role.ORGANIZER);
        assertThatThrownBy(() -> RoleCodes.fromCode("admin")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RoleCodes.fromCode("ORGANIZER")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[B-F01-06] hash da chave: SHA-256 hexadecimal de 64 caracteres")
    void partnerKeyHash() {
        assertThat(PartnerKeyHash.of("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(PartnerKeyHash.of("outra")).matches("[0-9a-f]{64}");
    }
}
