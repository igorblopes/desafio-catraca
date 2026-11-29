package br.com.catraca.payments.application;

import java.time.Duration;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import br.com.catraca.payments.domain.DelayRange;
import br.com.catraca.payments.domain.SimulatedGatewayRules;
import br.com.catraca.tickets.api.spi.CardDecision;
import br.com.catraca.tickets.api.spi.CardPolicy;

/**
 * Gateway simulado, único modo suportado (sem credenciais nem rede). Faixas configuráveis em
 * {@code catraca.payments.gateway.*}: oficiais ({@code 2s..4s} e {@code 30s..40s}) no perfil padrão;
 * reduzidas só em {@code application-test.yml}. A faixa rápida é sorteada em 2–4 s para que a
 * confirmação do final 0001 seja observada em até 5 s com o polling do worker (BRF-02).
 */
@Component
class SimulatedCardPolicy implements CardPolicy {

    private static final Logger log = LoggerFactory.getLogger(SimulatedCardPolicy.class);

    private final DelayRange fast;
    private final DelayRange slow;
    private final RandomGenerator random;

    SimulatedCardPolicy(@Value("${catraca.payments.gateway.mode}") String mode,
            @Value("${catraca.payments.gateway.fast-range}") String fastRange,
            @Value("${catraca.payments.gateway.slow-range}") String slowRange,
            @Value("${catraca.payments.gateway.seed:}") String seed) {
        if (!"simulated".equals(mode)) {
            throw new IllegalStateException("modo de gateway não suportado: " + mode + " (único modo: simulated)");
        }
        this.fast = DelayRange.parse(fastRange);
        this.slow = DelayRange.parse(slowRange);
        this.random = seed == null || seed.isBlank() ? new SplittableRandom() : new SplittableRandom(Long.parseLong(seed));
        log.info("payment.gateway mode=simulated fastRange={} slowRange={}", fast, slow);
    }

    @Override
    public CardDecision evaluate(String cardNumber) {
        return SimulatedGatewayRules.classify(cardNumber)
                .map(rule -> CardDecision.of(SimulatedGatewayRules.last4(cardNumber), rule.outcome(), delay(rule)))
                .orElseGet(CardDecision::invalid);
    }

    private Duration delay(SimulatedGatewayRules.Rule rule) {
        DelayRange range = rule.speed() == SimulatedGatewayRules.Speed.SLOW ? slow : fast;
        synchronized (random) {
            return range.sample(random);
        }
    }
}
