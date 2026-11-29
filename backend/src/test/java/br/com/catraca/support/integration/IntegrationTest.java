package br.com.catraca.support.integration;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Teste de integração com a aplicação real e o PostgreSQL efêmero dos gates ({@code db-test}).
 *
 * <ul>
 *   <li>Sobe o contexto completo num servidor HTTP real em porta aleatória.</li>
 *   <li>Ativa o perfil {@code test} (atrasos reduzidos do gateway: nunca evidência dos tempos
 *       oficiais).</li>
 *   <li>Importa {@link TestDatabaseGuard}: o contexto não sobe se o banco não for o
 *       {@code db-test}, para que nenhum teste toque o banco de desenvolvimento.</li>
 * </ul>
 *
 * <p>Classes com esta anotação terminam em {@code IT} e rodam no Failsafe (GATE-06).
 * Isolamento: ver testing-guide.md §17 (schema próprio por teste; sem depender de rollback
 * quando há HTTP real, várias threads ou várias conexões).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestDatabaseGuard.class)
@Tag("integration")
public @interface IntegrationTest {
}
