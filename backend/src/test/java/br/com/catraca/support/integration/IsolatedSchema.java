package br.com.catraca.support.integration;

import java.util.Locale;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Schema PostgreSQL exclusivo de um teste, removido no {@link #close()} (com {@code CASCADE}).
 *
 * <p>Uso: testes técnicos que precisam de tabelas próprias e que envolvem várias conexões,
 * várias threads ou HTTP real, casos em que rollback transacional não isola nada
 * (testing-guide.md §17). O nome tem um sufixo aleatório, então execuções repetidas ou
 * simultâneas nunca compartilham tabelas. Referencie as tabelas sempre qualificadas
 * ({@code schema.tabela}).
 */
public final class IsolatedSchema implements AutoCloseable {

    private final JdbcTemplate jdbc;
    private final String name;

    private IsolatedSchema(JdbcTemplate jdbc, String name) {
        this.jdbc = jdbc;
        this.name = name;
    }

    /** Cria {@code it_<prefixo>_<aleatório>}; o prefixo aceita só letras, números e "_". */
    public static IsolatedSchema create(JdbcTemplate jdbc, String prefix) {
        if (!prefix.matches("[a-z0-9_]{1,20}")) {
            throw new IllegalArgumentException("prefixo inválido para schema de teste: " + prefix);
        }
        String name = ("it_" + prefix + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12))
                .toLowerCase(Locale.ROOT);
        jdbc.execute("create schema " + name);
        return new IsolatedSchema(jdbc, name);
    }

    public String name() {
        return name;
    }

    /** Nome qualificado de uma tabela deste schema. */
    public String table(String table) {
        return name + "." + table;
    }

    @Override
    public void close() {
        jdbc.execute("drop schema if exists " + name + " cascade");
    }
}
