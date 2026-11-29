package br.com.catraca;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Smoke test da baseline: o contexto web sobe e os health checks respondem. Não testa regra
 * de negócio.
 *
 * <p>Desde o Passo 06 a aplicação usa PostgreSQL + Flyway. Este teste roda sem banco
 * (build do Maven, sem Docker): exclui DataSource e Flyway e desliga a validação do grupo
 * de readiness, que inclui o indicador {@code db}. A verificação com banco real é feita
 * pelo ambiente do Compose ({@code tests/infrastructure/smoke.sh}) e, a partir do Passo 07,
 * pelos testes de integração com o {@code db-test}.
 */
@SpringBootTest(properties = {
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration",
        "management.endpoint.health.validate-group-membership=false",
        // F03: sem banco, o worker de pagamentos não tem o que processar.
        "catraca.payments.worker.enabled=false"
})
@AutoConfigureMockMvc
class CatracaApplicationSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    /** Sem banco neste teste: os repositórios da fundação recebem um cliente JDBC substituto. */
    @MockitoBean
    private JdbcClient jdbcClient;

    /** F03: o núcleo de compra e o worker abrem transações programáticas; sem banco, um substituto. */
    @MockitoBean
    private PlatformTransactionManager transactionManager;

    @Test
    void healthEndpointReportsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void livenessProbeIsExposed() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void onlyHealthIsExposedByActuator() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isNotFound());
    }
}
