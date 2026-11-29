package br.com.catraca.support.partner;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.identity.domain.PartnerKeyHash;

/**
 * Parceiros de teste com chave real (hash SHA-256 como a F01 grava). Cada chamada cria um parceiro
 * e uma chave novos, para que nenhum teste dependa da seed nem de outro teste.
 */
public final class PartnerFixtures {

    private final JdbcTemplate jdbc;

    public PartnerFixtures(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Parceiro com a chave em claro que o teste manda no cabeçalho. */
    public record TestPartner(UUID id, String key) {
    }

    public TestPartner partner() {
        return partner(true);
    }

    public TestPartner partner(boolean active) {
        UUID id = UUID.randomUUID();
        String key = "chave-f04-" + UUID.randomUUID();
        jdbc.update("insert into partner_credentials (id, name, key_hash, active) values (?, ?, ?, ?)", id,
                "f04-" + id, PartnerKeyHash.of(key), active);
        return new TestPartner(id, key);
    }
}
