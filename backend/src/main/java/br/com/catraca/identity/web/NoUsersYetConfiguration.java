package br.com.catraca.identity.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/**
 * Provisório até a F01. Existe para o Spring não criar um usuário padrão com a senha escrita no
 * log, com ou sem servidor web.
 */
@Configuration(proxyBeanMethods = false)
public class NoUsersYetConfiguration {

    @Bean
    UserDetailsService noUsersYet() {
        return username -> {
            throw new UsernameNotFoundException("nenhuma conta cadastrada nesta versão");
        };
    }
}
