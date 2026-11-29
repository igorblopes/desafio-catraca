package br.com.catraca.shared.seed;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Executa a seed de desenvolvimento quando o perfil {@code seed} está ativo.
 *
 * <p>Ordem na subida: Flyway (durante a criação do contexto) → este runner → aplicação
 * pronta ({@code /actuator/health/readiness} = UP). Uma falha aqui encerra a aplicação,
 * então o ambiente nunca é anunciado como pronto com a seed quebrada.
 *
 * <p>O mesmo runner é usado pelo comando {@code scripts/seed.sh}, que sobe um processo
 * sem servidor web só para reaplicar a seed (idempotente) e terminar.
 *
 * <p>Situação no Passo 06: nenhuma contribuição registrada. As contas obrigatórias
 * (Organizador A, Organizador B, Participante) e a chave de parceiro chegam com a F01.
 */
@Component
@Profile("seed")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);

    private final ObjectProvider<SeedContributor> contributors;
    private final TransactionOperations transactions;
    private final String environment;

    public SeedRunner(ObjectProvider<SeedContributor> contributors,
                      TransactionOperations transactions,
                      @Value("${catraca.environment:local}") String environment) {
        this.contributors = contributors;
        this.transactions = transactions;
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        runAll(contributors.orderedStream().toList());
    }

    void runAll(List<SeedContributor> ordered) {
        if (ordered.isEmpty()) {
            log.info("catraca.seed status=NO_CONTRIBUTORS env={} contributors=0 "
                    + "detail=\"no business seed registered yet; accounts arrive with F01\"", environment);
            return;
        }
        long start = System.nanoTime();
        for (SeedContributor contributor : ordered) {
            try {
                transactions.executeWithoutResult(status -> contributor.seed());
                log.info("catraca.seed contributor={} status=APPLIED", contributor.name());
            } catch (RuntimeException e) {
                log.error("catraca.seed status=FAILED env={} contributor={}", environment, contributor.name(), e);
                throw new IllegalStateException("Seed failed in contributor '" + contributor.name() + "'", e);
            }
        }
        long durationMs = (System.nanoTime() - start) / 1_000_000;
        log.info("catraca.seed status=OK env={} contributors={} durationMs={}", environment, ordered.size(), durationMs);
    }
}
