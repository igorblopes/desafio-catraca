package br.com.catraca.shared.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import br.com.catraca.support.integration.IntegrationTest;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class LogMaskingIT {

    private static final Logger log = LoggerFactory.getLogger(LogMaskingIT.class);

    @Test
    @DisplayName("[TS-FND-009][LOG-01] log JSON com requestId, sem número de cartão nem chave")
    void logsAreJsonAndMasked(CapturedOutput output) {
        // Montados em tempo de execução para o literal não aparecer em nenhum relatório.
        String card = "4000".concat("0000").concat("0000").concat("0001");
        String key = "chave-ficticia-" + System.nanoTime();
        MDC.put("requestId", "it-request-0001");
        try {
            log.warn("compra recusada cartao={} X-Api-Key: {}", card, key);
        } finally {
            MDC.remove("requestId");
        }
        String line = output.getAll().lines().filter(l -> l.contains("compra recusada")).findFirst().orElseThrow();
        assertThat(line).startsWith("{").contains("\"requestId\":\"it-request-0001\"")
                .contains("************0001").doesNotContain(card).doesNotContain(key);
    }
}
