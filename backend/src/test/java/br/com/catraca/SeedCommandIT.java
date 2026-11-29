package br.com.catraca;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * O comando {@code scripts/seed.sh} sobe a aplicação sem servidor web. Usa a conexão do banco de
 * testes definida pelas variáveis de ambiente do {@code docker-compose.gates.yml}.
 */
@Tag("integration")
@ExtendWith(OutputCaptureExtension.class)
class SeedCommandIT {

    @Test
    @DisplayName("[TS-FND-008][TS-F01-009][AC-ENG-005] a seed por comando roda sem servidor web e sem senha gerada")
    void seedRunsWithoutWebServer(CapturedOutput output) {
        assertThat(System.getenv("SPRING_DATASOURCE_URL")).contains("//db-test:");
        try (var context = new SpringApplicationBuilder(CatracaApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("test", "seed")
                .run()) {
            assertThat(context.isRunning()).isTrue();
        }
        // Desde a F01 há uma contribuição (identity): contas e chave de desenvolvimento.
        assertThat(output.getAll()).contains("catraca.seed contributor=identity status=APPLIED")
                .contains("catraca.seed status=OK")
                .doesNotContain("Using generated security password");
    }
}
