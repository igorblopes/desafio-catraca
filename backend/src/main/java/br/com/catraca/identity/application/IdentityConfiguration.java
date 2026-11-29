package br.com.catraca.identity.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Codificador de senhas (security.md §3): {@code DelegatingPasswordEncoder} com BCrypt (custo 10)
 * como padrão. O hash gravado tem o prefixo {@code {bcrypt}$2a$10$}.
 */
@Configuration(proxyBeanMethods = false)
class IdentityConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
