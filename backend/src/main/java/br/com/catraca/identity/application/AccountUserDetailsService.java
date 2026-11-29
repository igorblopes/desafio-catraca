package br.com.catraca.identity.application;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import br.com.catraca.identity.domain.EmailAddress;
import br.com.catraca.identity.persistence.JdbcUserAccounts;

/**
 * Contas de {@code users} para o {@code DaoAuthenticationProvider}. O "username" devolvido é o id
 * (UUID), não o e-mail, para o principal autenticado nunca carregar o e-mail. Substitui o
 * provisório {@code NoUsersYetConfiguration} da FND e impede o Spring Boot de criar um usuário em
 * memória com senha gerada no log.
 */
@Service
class AccountUserDetailsService implements UserDetailsService {

    private final JdbcUserAccounts accounts;

    AccountUserDetailsService(JdbcUserAccounts accounts) {
        this.accounts = accounts;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return accounts.findByEmail(EmailAddress.normalize(email))
                .map(a -> User.withUsername(a.id().toString())
                        .password(a.passwordHash())
                        .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + a.role().name())))
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("conta não encontrada"));
    }
}
