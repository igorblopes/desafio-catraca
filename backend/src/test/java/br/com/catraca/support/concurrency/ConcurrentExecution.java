package br.com.catraca.support.concurrency;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Dispara N tarefas ao mesmo tempo e coleta o resultado de cada uma (utilitário dos testes de
 * concorrência; testing-guide.md §12).
 *
 * <p>Garantias: (1) uma thread por tarefa; (2) nenhuma tarefa começa antes de todas estarem
 * prontas (barreira de largada com {@link CountDownLatch}); (3) prazo total explícito, sem
 * espera indefinida; (4) exceções são resultados, não somem; (5) o executor é sempre
 * encerrado. Não conhece regras de negócio: quem chama decide o que a tarefa faz e como
 * classificar o resultado.
 *
 * <pre>{@code
 * var run = ConcurrentExecution.run(30, Duration.ofSeconds(30), i -> () -> purchase(i));
 * assertThat(run.countBy(Outcome::value)).containsEntry(202, 5L).containsEntry(409, 25L);
 * }</pre>
 */
public final class ConcurrentExecution {

    private ConcurrentExecution() {
    }

    /** Resultado de uma tarefa: valor devolvido ou exceção lançada, com tempos relativos à largada. */
    public record Outcome<T>(int index, T value, Throwable error, long startedNanos, long finishedNanos) {

        public boolean failed() {
            return error != null;
        }
    }

    /** Resultado de uma rodada. {@code outcomes} está na ordem dos índices (0..N-1). */
    public record Result<T>(List<Outcome<T>> outcomes, Duration elapsed, long maxStartSkewNanos) {

        public List<Throwable> errors() {
            return outcomes.stream().filter(Outcome::failed).map(Outcome::error).toList();
        }

        /** Contagem por chave (ex.: status HTTP), ordenada pela chave quando comparável. */
        public <K> Map<K, Long> countBy(Function<Outcome<T>, K> key) {
            Map<K, Long> counts = new TreeMap<>((a, b) -> String.valueOf(a).compareTo(String.valueOf(b)));
            outcomes.forEach(o -> counts.merge(key.apply(o), 1L, Long::sum));
            return Collections.unmodifiableMap(counts);
        }
    }

    /**
     * Executa {@code parallelism} tarefas simultâneas.
     *
     * @param parallelism quantidade de tarefas (e de threads), maior que zero
     * @param timeout prazo total da rodada, incluindo a preparação das threads
     * @param taskFactory cria a tarefa do índice {@code i}
     * @throws TimeoutException se a rodada não terminar no prazo (as tarefas são interrompidas)
     */
    public static <T> Result<T> run(int parallelism, Duration timeout, IntFunction<Callable<T>> taskFactory)
            throws InterruptedException, TimeoutException {
        if (parallelism < 1) {
            throw new IllegalArgumentException("parallelism deve ser maior que zero: " + parallelism);
        }
        Objects.requireNonNull(timeout, "timeout");
        long deadline = System.nanoTime() + timeout.toNanos();

        CountDownLatch ready = new CountDownLatch(parallelism);
        CountDownLatch start = new CountDownLatch(1);
        long[] startedAt = new long[parallelism];
        ExecutorService executor = Executors.newFixedThreadPool(parallelism);
        try {
            List<Future<Outcome<T>>> futures = new ArrayList<>(parallelism);
            for (int i = 0; i < parallelism; i++) {
                final int index = i;
                final Callable<T> task = Objects.requireNonNull(taskFactory.apply(i), "tarefa nula no índice " + i);
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    long began = System.nanoTime();
                    startedAt[index] = began;
                    try {
                        T value = task.call();
                        return new Outcome<>(index, value, null, began, System.nanoTime());
                    } catch (Exception | AssertionError e) {
                        return new Outcome<>(index, null, e, began, System.nanoTime());
                    }
                }));
            }
            if (!ready.await(remaining(deadline), TimeUnit.NANOSECONDS)) {
                throw new TimeoutException("as " + parallelism + " threads não ficaram prontas dentro de " + timeout);
            }
            long gun = System.nanoTime();
            start.countDown();

            List<Outcome<T>> outcomes = new ArrayList<>(parallelism);
            for (Future<Outcome<T>> future : futures) {
                try {
                    Outcome<T> o = future.get(remaining(deadline), TimeUnit.NANOSECONDS);
                    outcomes.add(new Outcome<>(o.index(), o.value(), o.error(), o.startedNanos() - gun, o.finishedNanos() - gun));
                } catch (java.util.concurrent.ExecutionException e) {
                    throw new IllegalStateException("falha inesperada do executor", e.getCause());
                } catch (TimeoutException e) {
                    throw new TimeoutException("a rodada de " + parallelism + " tarefas excedeu " + timeout);
                }
            }
            long minStart = Long.MAX_VALUE;
            long maxStart = Long.MIN_VALUE;
            for (long s : startedAt) {
                minStart = Math.min(minStart, s);
                maxStart = Math.max(maxStart, s);
            }
            return new Result<>(List.copyOf(outcomes), Duration.ofNanos(System.nanoTime() - gun), maxStart - minStart);
        } finally {
            executor.shutdownNow();
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("threads da rodada concorrente não terminaram após shutdownNow");
            }
        }
    }

    private static long remaining(long deadline) {
        return Math.max(0, deadline - System.nanoTime());
    }
}
