package br.com.catraca.identity.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import br.com.catraca.identity.domain.EmailAlreadyTakenException;
import br.com.catraca.identity.domain.RoleCodes;
import br.com.catraca.identity.domain.UserAccount;

/**
 * Única porta de leitura e escrita de {@code users}. A unicidade do e-mail é garantida pelo banco
 * ({@code users_email_key}), inclusive em cadastros concorrentes: não há consulta prévia.
 */
@Repository
public class JdbcUserAccounts {

    private static final String COLUMNS = "id, name, email, password_hash, role";

    private final JdbcClient jdbc;

    JdbcUserAccounts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Insere a conta numa única instrução (T-15).
     *
     * @throws EmailAlreadyTakenException se o e-mail já existir
     */
    public void insert(UserAccount account) {
        try {
            jdbc.sql("insert into users (id, email, password_hash, name, role) values (:id, :email, :hash, :name, :role)")
                    .param("id", account.id())
                    .param("email", account.email())
                    .param("hash", account.passwordHash())
                    .param("name", account.name())
                    .param("role", RoleCodes.code(account.role()))
                    .update();
        } catch (DuplicateKeyException e) {
            throw new EmailAlreadyTakenException();
        }
    }

    /**
     * Insere só se o e-mail ainda não existir (seed idempotente). Nunca altera a linha existente.
     *
     * @return {@code true} se a linha foi criada agora
     */
    public boolean insertIfAbsent(UserAccount account) {
        return jdbc.sql("""
                insert into users (id, email, password_hash, name, role) values (:id, :email, :hash, :name, :role)
                on conflict (email) do nothing""")
                .param("id", account.id())
                .param("email", account.email())
                .param("hash", account.passwordHash())
                .param("name", account.name())
                .param("role", RoleCodes.code(account.role()))
                .update() == 1;
    }

    public Optional<UserAccount> findByEmail(String normalizedEmail) {
        return jdbc.sql("select " + COLUMNS + " from users where email = :email")
                .param("email", normalizedEmail)
                .query(JdbcUserAccounts::map)
                .optional();
    }

    public Optional<UserAccount> findById(UUID id) {
        return jdbc.sql("select " + COLUMNS + " from users where id = :id")
                .param("id", id)
                .query(JdbcUserAccounts::map)
                .optional();
    }

    private static UserAccount map(ResultSet rs, int row) throws SQLException {
        return new UserAccount(rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("email"),
                rs.getString("password_hash"), RoleCodes.fromCode(rs.getString("role")));
    }
}
