package br.com.catraca.tickets.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.catraca.tickets.api.TicketLifecycle;
import br.com.catraca.tickets.domain.CrockfordTicketCodeGenerator;
import br.com.catraca.tickets.domain.TicketCodeGenerator;
import br.com.catraca.tickets.persistence.TicketWriteRepository;

@Configuration(proxyBeanMethods = false)
public class TicketsConfiguration {

    @Bean
    TicketCodeGenerator ticketCodeGenerator() {
        return new CrockfordTicketCodeGenerator();
    }

    @Bean
    TicketLifecycle ticketLifecycle(TicketWriteRepository tickets, TicketCodeGenerator codes) {
        return new TicketLifecycleService(tickets, codes);
    }
}
