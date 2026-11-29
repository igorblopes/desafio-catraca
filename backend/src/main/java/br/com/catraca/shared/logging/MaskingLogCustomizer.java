package br.com.catraca.shared.logging;

import org.springframework.boot.json.JsonWriter;
import org.springframework.boot.logging.structured.StructuredLoggingJsonMembersCustomizer;

/**
 * Aplica {@link SensitiveDataMasker} a todo texto dos logs JSON (mensagem, MDC e stack trace).
 * Registrado em {@code logging.structured.json.customizer} (application.yml).
 */
public class MaskingLogCustomizer implements StructuredLoggingJsonMembersCustomizer<Object> {

    @Override
    public void customize(JsonWriter.Members<Object> members) {
        members.applyingValueProcessor(JsonWriter.ValueProcessor.of(String.class, SensitiveDataMasker::mask));
    }
}
