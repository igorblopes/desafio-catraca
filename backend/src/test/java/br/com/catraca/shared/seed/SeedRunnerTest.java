package br.com.catraca.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.transaction.support.TransactionOperations;

/** Teste de infraestrutura do executor da seed (sem banco, sem regra de negócio). */
class SeedRunnerTest {

    private final List<String> calls = new ArrayList<>();

    private SeedRunner runner() {
        return new SeedRunner(new StaticListableBeanFactory().getBeanProvider(SeedContributor.class),
                TransactionOperations.withoutTransaction(), "test");
    }

    private SeedContributor contributor(String name, Runnable action) {
        return new SeedContributor() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public void seed() {
                calls.add(name);
                action.run();
            }
        };
    }

    @Test
    void withoutContributorsDoesNothingAndSucceeds() {
        runner().runAll(List.of());
        assertThat(calls).isEmpty();
    }

    @Test
    void runsContributorsInTheGivenOrder() {
        runner().runAll(List.of(contributor("a", () -> { }), contributor("b", () -> { })));
        assertThat(calls).containsExactly("a", "b");
    }

    @Test
    void failureStopsTheSeedAndNamesTheContributor() {
        SeedContributor failing = contributor("broken", () -> {
            throw new IllegalArgumentException("boom");
        });
        assertThatThrownBy(() -> runner().runAll(List.of(failing, contributor("never", () -> { }))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("broken");
        assertThat(calls).containsExactly("broken");
    }
}
