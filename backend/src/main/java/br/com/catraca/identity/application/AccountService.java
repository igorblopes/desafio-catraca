package br.com.catraca.identity.application;

import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import br.com.catraca.identity.api.Role;
import br.com.catraca.identity.domain.Registration;
import br.com.catraca.identity.domain.UserAccount;
import br.com.catraca.identity.persistence.JdbcUserAccounts;

/**
 * Cadastro de participante e verificação de credenciais (CAP-F01-004). A sessão HTTP é aberta e
 * fechada pela camada web; aqui ficam só as regras e a persistência.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final JdbcUserAccounts accounts;
    private final PasswordEncoder passwords;
    private final AuthenticationManager authentication;

    AccountService(JdbcUserAccounts accounts, PasswordEncoder passwords, AccountUserDetailsService users) {
        this.accounts = accounts;
        this.passwords = passwords;
        // Mecanismo oficial do Spring Security: compara com o hash e, para e-mail inexistente,
        // gasta o tempo de um BCrypt mesmo assim (não revela quais contas existem).
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(passwords);
        this.authentication = new ProviderManager(provider);
    }

    /**
     * Cria uma conta de participante. O papel é fixo: nada na entrada escolhe o papel
     * (AC-F01-005).
     *
     * @throws br.com.catraca.identity.domain.InvalidRegistrationException entrada inválida
     * @throws br.com.catraca.identity.domain.EmailAlreadyTakenException e-mail já usado
     */
    public AccountView registerParticipant(String name, String email, String password) {
        Registration registration = Registration.of(name, email, password);
        UserAccount account = new UserAccount(UUID.randomUUID(), registration.name(), registration.email(),
                passwords.encode(registration.password()), Role.PARTICIPANT);
        accounts.insert(account);
        log.info("auth.registered actorId={} role=participant", account.id());
        return AccountView.of(account);
    }

    /**
     * Confere e-mail e senha.
     *
     * @return o principal a guardar na sessão (id e papel lidos do banco)
     * @throws BadCredentialsException para e-mail inexistente ou senha errada, sem distinguir
     */
    public SessionPrincipal authenticate(String email, String password) {
        if (email == null || password == null || email.isBlank() || password.isEmpty()) {
            log.info("auth.login_failed reason=missing_field");
            throw new BadCredentialsException("credenciais inválidas");
        }
        UUID id;
        try {
            Authentication result = authentication.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password));
            id = UUID.fromString(result.getName());
        } catch (AuthenticationException e) {
            log.info("auth.login_failed reason=invalid_credentials");
            throw new BadCredentialsException("credenciais inválidas");
        }
        UserAccount account = accounts.findById(id).orElseThrow(() -> new BadCredentialsException("credenciais inválidas"));
        log.info("auth.login_succeeded actorId={} role={}", id, account.role());
        return new SessionPrincipal(id, account.role());
    }

    /** Conta atual para {@code GET /api/auth/me}; vazio se a conta não existir mais. */
    public Optional<AccountView> find(UUID id) {
        return accounts.findById(id).map(AccountView::of);
    }
}
