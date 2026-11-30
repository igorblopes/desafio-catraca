package br.com.catraca.cancellation.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import br.com.catraca.cancellation.api.CancellationResult.Cancelled;
import br.com.catraca.cancellation.api.CancellationResult.NotCancellable;
import br.com.catraca.events.api.EventStatus;

class CancellationRulesTest {

    @ParameterizedTest(name = "{0} -> cancelável={1}")
    @CsvSource({ "PUBLISHED,true", "DRAFT,false", "CANCELLED,false" })
    @DisplayName("[AC-F06-001][AC-F06-002][AC-F06-009] só publicado é cancelável; rascunho e cancelado (terminal) não")
    void onlyPublishedIsCancellable(EventStatus status, boolean expected) {
        assertThat(CancellationRules.isCancellable(status)).isEqualTo(expected);
    }

    @Test
    void nullStatusIsRejected() {
        assertThatNullPointerException().isThrownBy(() -> CancellationRules.isCancellable(null));
    }

    @Test
    @DisplayName("resultados: contagens não negativas e status atual obrigatório")
    void resultInvariants() {
        assertThat(new Cancelled(0, 0).pendingCancelled()).isZero();
        assertThatIllegalArgumentException().isThrownBy(() -> new Cancelled(-1, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new Cancelled(0, -1));
        assertThatNullPointerException().isThrownBy(() -> new NotCancellable(null));
        assertThat(new NotCancellable(EventStatus.CANCELLED).current()).isEqualTo(EventStatus.CANCELLED);
    }
}
