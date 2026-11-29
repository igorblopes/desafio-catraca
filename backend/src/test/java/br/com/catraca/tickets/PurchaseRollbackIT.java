package br.com.catraca.tickets;

import static br.com.catraca.support.purchases.PurchaseFixtures.card;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import br.com.catraca.support.integration.IntegrationTest;
import br.com.catraca.support.purchases.PurchaseFixtures;
import br.com.catraca.tickets.api.PurchaseCommand;
import br.com.catraca.tickets.api.PurchaseService;
import br.com.catraca.tickets.api.spi.PaymentScheduler;

/**
 * Atomicidade da compra (T-01): se o agendamento do pagamento falha, o ingresso {@code pending}
 * criado na mesma transação é desfeito e a vaga não fica presa.
 */
@IntegrationTest
class PurchaseRollbackIT {

    @LocalServerPort
    private int port;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PasswordEncoder passwords;
    @Autowired
    private PurchaseService purchases;
    @MockitoBean
    private PaymentScheduler scheduler;

    @Test
    @DisplayName("[CT-F03-001][T-01] falha ao agendar o pagamento desfaz o ingresso: nenhum ingresso, nenhum job, vaga livre")
    void schedulerFailureRollsBackTicket() {
        PurchaseFixtures f = new PurchaseFixtures(jdbc, passwords, port);
        doThrow(new IllegalStateException("falha simulada no agendamento")).when(scheduler).schedule(any(), any());
        UUID event = f.publishedEvent(1);
        UUID buyer = f.fixtures().user("participant");
        assertThatThrownBy(() -> purchases.purchase(PurchaseCommand.storefront(event, buyer, card("0001"))))
                .hasMessageContaining("falha simulada");
        assertThat(f.tickets(event)).isZero();
        assertThat(f.jobs(event)).isZero();
        assertThat(f.occupied(event)).isZero();
    }
}
