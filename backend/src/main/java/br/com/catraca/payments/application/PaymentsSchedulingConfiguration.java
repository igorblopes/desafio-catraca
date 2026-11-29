package br.com.catraca.payments.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o agendador do Spring só na aplicação web (o comando de seed não processa pagamentos). */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
@ConditionalOnBooleanProperty(name = "catraca.payments.worker.enabled", matchIfMissing = true)
@EnableScheduling
class PaymentsSchedulingConfiguration {
}
