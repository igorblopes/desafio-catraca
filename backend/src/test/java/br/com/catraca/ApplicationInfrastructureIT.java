package br.com.catraca;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;

import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.integration.TestDatabaseGuard.VerifiedTestDatabase;

/**
 * Integração real da baseline: aplicação completa + PostgreSQL efêmero ({@code db-test}) +
 * HTTP real. Não exercita regra de negócio (não existe nenhuma implementada).
 */
@IntegrationTest
class ApplicationInfrastructureIT {

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private VerifiedTestDatabase database;

    @Value("${local.server.port}")
    private int port;

    private HttpResponse<String> get(String path) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10)).GET().build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    @DisplayName("[INFRA-IT-01] o contexto usa o banco efêmero de testes, nunca o de desenvolvimento")
    void usesTheTestDatabase() {
        assertThat(database.host()).isEqualTo("db-test");
        assertThat(jdbc.queryForObject("select current_database()", String.class)).isEqualTo("catraca_test");
    }

    @Test
    @DisplayName("[INFRA-IT-02] o banco é PostgreSQL 17, a mesma versão do produto")
    void isPostgres17() {
        assertThat(jdbc.queryForObject("show server_version", String.class)).startsWith("17.");
    }

    @Test
    @DisplayName("[INFRA-IT-03] o Flyway aplicou todas as migrations do classpath, sem falhas")
    void flywayAppliedAllMigrations() throws IOException {
        int files = new PathMatchingResourcePatternResolver().getResources("classpath*:db/migration/*.sql").length;
        assertThat(jdbc.queryForObject("select to_regclass('public.flyway_schema_history') is not null", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where not success", Integer.class)).isZero();
        assertThat(jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success and type <> 'SCHEMA'", Integer.class))
                .as("migrations aplicadas = arquivos .sql em db/migration")
                .isEqualTo(files);
    }

    @Test
    @DisplayName("[INFRA-IT-04] isolamento padrão das transações é READ COMMITTED (ADR-004)")
    void defaultIsolationIsReadCommitted() {
        assertThat(jdbc.queryForObject("show transaction_isolation", String.class)).isEqualTo("read committed");
    }

    @Test
    @DisplayName("[INFRA-IT-05] readiness por HTTP real = UP, incluindo o indicador do banco")
    void readinessIsUpOverHttp() throws Exception {
        HttpResponse<String> response = get("/actuator/health/readiness");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"UP\"");
    }

    @Test
    @DisplayName("[INFRA-IT-06] rota inexistente em /api responde 404 em JSON e o Actuator só expõe health")
    void unknownApiRouteAndActuatorExposure() throws Exception {
        HttpResponse<String> unknown = get("/api/__it_probe");
        assertThat(unknown.statusCode()).isEqualTo(404);
        assertThat(unknown.headers().firstValue("Content-Type")).hasValueSatisfying(v -> assertThat(v).contains("json"));
        assertThat(unknown.body()).contains("\"path\":\"/api/__it_probe\"");
        assertThat(get("/actuator/env").statusCode()).isEqualTo(404);
    }
}
