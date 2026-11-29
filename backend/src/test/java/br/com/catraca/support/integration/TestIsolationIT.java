package br.com.catraca.support.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.support.concurrency.ConcurrentExecution;

/**
 * Valida a infraestrutura de isolamento e de concorrência dos testes contra PostgreSQL real.
 *
 * <p><strong>Não é evidência de R07.</strong> O cenário de "vagas" abaixo usa uma tabela
 * técnica num schema descartável para provar que o utilitário de concorrência produz disputa
 * real entre conexões e que a contagem de resultados confere com o estado persistido. A
 * prova da R07 (CONC-01/02) só existe quando a F03/F04 implementarem a compra real.
 */
@IntegrationTest
class TestIsolationIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate tx;

    @Test
    @DisplayName("[ISO-IT-01] schemas isolados com a mesma tabela não compartilham dados e somem no close")
    void isolatedSchemasDoNotShareData() {
        String nameA;
        try (IsolatedSchema a = IsolatedSchema.create(jdbc, "iso"); IsolatedSchema b = IsolatedSchema.create(jdbc, "iso")) {
            nameA = a.name();
            assertThat(a.name()).isNotEqualTo(b.name());
            for (IsolatedSchema s : new IsolatedSchema[] {a, b}) {
                jdbc.execute("create table " + s.table("item") + " (id int primary key)");
            }
            jdbc.update("insert into " + a.table("item") + " values (1), (2)");
            assertThat(jdbc.queryForObject("select count(*) from " + a.table("item"), Integer.class)).isEqualTo(2);
            assertThat(jdbc.queryForObject("select count(*) from " + b.table("item"), Integer.class)).isZero();
        }
        assertThat(jdbc.queryForObject("select count(*) from information_schema.schemata where schema_name = ?",
                Integer.class, nameA)).isZero();
    }

    /**
     * Duas rodadas, cada uma com schema novo, como o fluxo oficial (CONC-01 e CONC-02 em dois
     * eventos novos). 30 transações disputam 5 "vagas" técnicas com {@code SELECT ... FOR UPDATE}.
     */
    @RepeatedTest(value = 2, name = "[CONC-HARNESS-01] rodada {currentRepetition}: 30 transações simultâneas, 5 aceitas, estado persistido confere")
    void concurrentTransactionsAgainstRealPostgres() throws Exception {
        int capacity = 5;
        int requests = 30;
        Set<Integer> backendPids = ConcurrentHashMap.newKeySet();
        try (IsolatedSchema schema = IsolatedSchema.create(jdbc, "conc")) {
            jdbc.execute("create table " + schema.table("slot") + " (id int primary key, capacity int not null, taken int not null)");
            jdbc.execute("create table " + schema.table("claim") + " (worker int primary key)");
            jdbc.update("insert into " + schema.table("slot") + " values (1, ?, 0)", capacity);

            var result = ConcurrentExecution.run(requests, Duration.ofSeconds(60), worker -> () -> tx.execute(status -> {
                backendPids.add(jdbc.queryForObject("select pg_backend_pid()", Integer.class));
                var row = jdbc.queryForMap("select capacity, taken from " + schema.table("slot") + " where id = 1 for update");
                int taken = ((Number) row.get("taken")).intValue();
                if (taken >= ((Number) row.get("capacity")).intValue()) {
                    return "REJECTED";
                }
                jdbc.update("update " + schema.table("slot") + " set taken = taken + 1 where id = 1");
                jdbc.update("insert into " + schema.table("claim") + " values (?)", worker);
                return "ACCEPTED";
            }));

            assertThat(result.errors()).as("nenhum erro inesperado").isEmpty();
            assertThat(result.countBy(ConcurrentExecution.Outcome::value))
                    .containsEntry("ACCEPTED", (long) capacity)
                    .containsEntry("REJECTED", (long) (requests - capacity))
                    .hasSize(2);
            assertThat(jdbc.queryForObject("select taken from " + schema.table("slot") + " where id = 1", Integer.class))
                    .isEqualTo(capacity);
            assertThat(jdbc.queryForList("select worker from " + schema.table("claim"), Integer.class))
                    .as("registros persistidos = tarefas aceitas")
                    .containsExactlyInAnyOrderElementsOf(result.outcomes().stream()
                            .filter(o -> "ACCEPTED".equals(o.value())).map(ConcurrentExecution.Outcome::index).toList());
            assertThat(backendPids).as("transações em várias conexões reais do pool").hasSizeGreaterThan(1);
        }
    }
}
