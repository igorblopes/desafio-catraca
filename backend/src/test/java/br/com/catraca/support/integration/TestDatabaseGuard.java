package br.com.catraca.support.integration;

import java.net.URI;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Impede que testes de integração rodem contra um banco que não seja o de testes.
 *
 * <p>O host do {@code spring.datasource.url} precisa estar em
 * {@code catraca.test.allowed-db-hosts} (padrão: {@code db-test}, o serviço efêmero do
 * {@code docker-compose.gates.yml}). Caso contrário o contexto falha ao subir com uma
 * mensagem explícita, em vez de gravar dados de teste no banco de desenvolvimento.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestDatabaseGuard {

    /** Marcador exposto como bean para que os testes confirmem que o guarda rodou. */
    public record VerifiedTestDatabase(String host, String url) {
    }

    @Bean
    VerifiedTestDatabase verifiedTestDatabase(
            @Value("${spring.datasource.url:}") String url,
            @Value("${catraca.test.allowed-db-hosts:db-test}") String allowedHosts) {
        if (url.isBlank()) {
            throw new IllegalStateException("Teste de integração sem spring.datasource.url. Rode pelos gates "
                    + "(./scripts/gates.sh), que sobem o PostgreSQL efêmero db-test.");
        }
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new IllegalStateException("Testes de integração exigem PostgreSQL (mesmo banco do produto); recebido: " + url);
        }
        String host = URI.create(url.substring("jdbc:".length())).getHost();
        List<String> allowed = Arrays.stream(allowedHosts.split(",")).map(String::trim).toList();
        if (host == null || !allowed.contains(host)) {
            throw new IllegalStateException("Banco recusado para testes: host '" + host + "' não está em "
                    + "catraca.test.allowed-db-hosts=" + allowed + ". Os testes nunca usam o banco de desenvolvimento.");
        }
        return new VerifiedTestDatabase(host, url);
    }
}
