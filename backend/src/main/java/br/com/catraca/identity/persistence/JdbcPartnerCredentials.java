package br.com.catraca.identity.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Leitura e seed de {@code partner_credentials}. Só o hash SHA-256 da chave é gravado. */
@Repository
public class JdbcPartnerCredentials {

    private final JdbcClient jdbc;

    JdbcPartnerCredentials(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Id do parceiro ativo com este hash; vazio se não existir ou estiver inativo. */
    public Optional<UUID> findActiveIdByKeyHash(String keyHash) {
        return jdbc.sql("select id from partner_credentials where key_hash = :hash and active")
                .param("hash", keyHash)
                .query(UUID.class)
                .optional();
    }

    /**
     * Insere o parceiro se não houver outro com o mesmo nome ou o mesmo hash (seed idempotente).
     * Nunca altera nem reativa a linha existente.
     *
     * @return {@code true} se a linha foi criada agora
     */
    public boolean insertIfAbsent(UUID id, String name, String keyHash) {
        return jdbc.sql("""
                insert into partner_credentials (id, name, key_hash, active) values (:id, :name, :hash, true)
                on conflict do nothing""")
                .param("id", id)
                .param("name", name)
                .param("hash", keyHash)
                .update() == 1;
    }

    /** Estado da credencial de nome dado, para o diagnóstico da seed: hash e se está ativa. */
    public Optional<StoredPartner> findByName(String name) {
        return jdbc.sql("select key_hash, active from partner_credentials where name = :name")
                .param("name", name)
                .query((rs, row) -> new StoredPartner(rs.getString("key_hash"), rs.getBoolean("active")))
                .optional();
    }

    /** Linha de {@code partner_credentials} sem o id. */
    public record StoredPartner(String keyHash, boolean active) {
    }
}
