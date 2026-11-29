package br.com.catraca.support.concurrency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Testes do utilitário de concorrência (sem banco, sem regra de negócio). */
class ConcurrentExecutionTest {

    @Test
    @DisplayName("[CONC-UTIL-01] as 30 tarefas estão em execução ao mesmo tempo")
    void allTasksRunAtTheSameTime() throws Exception {
        int n = 30;
        CountDownLatch allInside = new CountDownLatch(n);
        // Cada tarefa só termina quando TODAS estiverem dentro dela: prova de simultaneidade real.
        var result = ConcurrentExecution.run(n, Duration.ofSeconds(20), i -> () -> {
            allInside.countDown();
            return allInside.await(10, TimeUnit.SECONDS);
        });
        assertThat(result.errors()).isEmpty();
        assertThat(result.outcomes()).hasSize(n).allMatch(o -> Boolean.TRUE.equals(o.value()));
    }

    @Test
    @DisplayName("[CONC-UTIL-02] cada tarefa roda em thread própria e os resultados mantêm o índice")
    void oneThreadPerTaskAndOrderedOutcomes() throws Exception {
        Set<String> threads = ConcurrentHashMap.newKeySet();
        var result = ConcurrentExecution.run(12, Duration.ofSeconds(10), i -> () -> {
            threads.add(Thread.currentThread().getName());
            return i * 10;
        });
        assertThat(threads).hasSize(12);
        assertThat(result.outcomes()).extracting(ConcurrentExecution.Outcome::index).containsExactly(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11);
        assertThat(result.outcomes()).extracting(ConcurrentExecution.Outcome::value).containsExactly(0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110);
    }

    @Test
    @DisplayName("[CONC-UTIL-03] exceções viram resultados contáveis, sem interromper as outras tarefas")
    void exceptionsAreCollected() throws Exception {
        var result = ConcurrentExecution.run(10, Duration.ofSeconds(10), i -> () -> {
            if (i % 2 == 0) {
                throw new IllegalStateException("falha " + i);
            }
            return "ok";
        });
        assertThat(result.errors()).hasSize(5).allMatch(e -> e instanceof IllegalStateException);
        assertThat(result.countBy(o -> o.failed() ? "erro" : o.value())).containsEntry("erro", 5L).containsEntry("ok", 5L);
    }

    @Test
    @DisplayName("[CONC-UTIL-04] o prazo é respeitado: rodada que não termina falha com TimeoutException")
    void timeoutIsEnforced() {
        AtomicInteger interrupted = new AtomicInteger();
        long began = System.nanoTime();
        assertThatThrownBy(() -> ConcurrentExecution.run(3, Duration.ofMillis(500), i -> () -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                interrupted.incrementAndGet();
                throw e;
            }
            return null;
        })).isInstanceOf(TimeoutException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - began)).isLessThan(Duration.ofSeconds(10));
        assertThat(interrupted.get()).as("tarefas interrompidas no encerramento").isEqualTo(3);
    }

    @Test
    @DisplayName("[CONC-UTIL-05] parâmetros inválidos são rejeitados")
    void invalidParallelism() {
        assertThatThrownBy(() -> ConcurrentExecution.run(0, Duration.ofSeconds(1), i -> () -> null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
