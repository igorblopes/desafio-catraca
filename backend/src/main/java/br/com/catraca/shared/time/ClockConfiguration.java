package br.com.catraca.shared.time;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio injetável (FND spec §19). Regras de domínio que dependem de "agora" recebem este
 * {@link Clock}; instantes gravados pelo banco usam {@code now()} do PostgreSQL.
 */
@Configuration(proxyBeanMethods = false)
public class ClockConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
