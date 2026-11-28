package br.com.catraca.shared.seed;

/**
 * Contribuição de um módulo para a seed de desenvolvimento (architecture.md §24, TASK-FND-008).
 *
 * <p>Cada módulo que precisa de dados iniciais registra um bean que implementa esta interface
 * (ex.: {@code identity.seed.IdentitySeedContributor} na F01). A ordem entre contribuições segue
 * {@link org.springframework.core.annotation.Order} (menor primeiro). O {@link SeedRunner}
 * executa todas depois das migrations Flyway e antes de a aplicação ficar pronta.
 *
 * <p>Regras obrigatórias para quem implementa:
 * <ul>
 *   <li><b>Idempotência:</b> rodar 2× não cria linhas novas. Use
 *       {@code INSERT ... ON CONFLICT (<chave natural>) DO NOTHING} (e-mail, nome do parceiro,
 *       título + organizador do evento de exemplo).</li>
 *   <li><b>Não sobrescrever nem apagar:</b> nada de {@code UPDATE}/{@code DELETE}/{@code TRUNCATE}
 *       sobre dados existentes; eventos e ingressos criados pelo uso nunca são tocados.</li>
 *   <li><b>Credenciais só locais:</b> valores simulados vindos de variáveis {@code CATRACA_SEED_*};
 *       nunca registrar senhas ou chaves em log.</li>
 *   <li><b>Falha explícita:</b> lançar exceção em caso de erro; a subida é interrompida.</li>
 * </ul>
 */
public interface SeedContributor {

    /** Nome curto usado nos logs (ex.: {@code identity}). */
    String name();

    /** Aplica a contribuição. Executado dentro de uma transação própria. */
    void seed();
}
