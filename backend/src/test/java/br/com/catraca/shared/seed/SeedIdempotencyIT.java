package br.com.catraca.shared.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.catraca.support.integration.IntegrationTest;

@IntegrationTest
class SeedIdempotencyIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Test
    @DisplayName("[TS-FND-008] reexecutar a seed não cria linhas novas")
    void runningTwiceKeepsCounts() {
        String name = "seed-it-" + UUID.randomUUID();
        SeedContributor contributor = new SeedContributor() {
            @Override
            public String name() {
                return "it";
            }

            @Override
            public void seed() {
                jdbc.update("insert into partner_credentials (id, name, key_hash) values (?, ?, ?) "
                        + "on conflict (name) do nothing", UUID.randomUUID(), name, UUID.randomUUID().toString());
            }
        };
        SeedRunner runner = new SeedRunner(null, transactions, "it");
        try {
            runner.runAll(List.of(contributor));
            int first = count(name);
            runner.runAll(List.of(contributor));
            assertThat(first).isEqualTo(1);
            assertThat(count(name)).isEqualTo(first);
        } finally {
            jdbc.update("delete from partner_credentials where name = ?", name);
        }
    }

    private int count(String name) {
        return jdbc.queryForObject("select count(*) from partner_credentials where name = ?", Integer.class, name);
    }
}
