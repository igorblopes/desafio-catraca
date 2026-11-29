package br.com.catraca.support.purchases;

import java.time.Duration;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.catraca.support.integration.BrowserSession;
import br.com.catraca.support.integration.BrowserSession.Response;
import br.com.catraca.support.integration.Fixtures;

/**
 * Apoio dos testes da F03: contas reais (com senha) para sessões HTTP, eventos publicados, compras
 * pela rota da vitrine e espera limitada por condições observáveis no banco (sem sleeps fixos).
 * Os números de cartão são montados aqui a partir do final, para que nenhum teste precise repetir
 * números completos (nem em nomes de teste, que aparecem nos relatórios).
 */
public final class PurchaseFixtures {

    public static final String PASSWORD = "senha-de-teste-1";

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final int port;
    private final Fixtures fixtures;

    public PurchaseFixtures(JdbcTemplate jdbc, PasswordEncoder passwords, int port) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.port = port;
        this.fixtures = new Fixtures(jdbc);
    }

    /** Cartão de teste de 16 dígitos com o final pedido (ex.: {@code "0001"}). */
    public static String card(String last4) {
        return "400000000000" + last4;
    }

    public Fixtures fixtures() {
        return fixtures;
    }

    /** Conta com senha real e sessão autenticada. */
    public record Account(UUID id, String email, BrowserSession session) {
    }

    public Account participant() {
        return account("participant");
    }

    public Account organizer() {
        return account("organizer");
    }

    public Account account(String role) {
        UUID id = UUID.randomUUID();
        String email = role + "-" + id + "@f03.test";
        jdbc.update("insert into users (id, email, password_hash, name, role) values (?, ?, ?, ?, ?)", id, email,
                passwords.encode(PASSWORD), "Conta " + role, role);
        BrowserSession session = new BrowserSession(port);
        Response login = session.login(email, PASSWORD);
        if (login.status() != 200) {
            throw new IllegalStateException("login falhou: " + login.status());
        }
        return new Account(id, email, session);
    }

    public UUID publishedEvent(UUID organizerId, int capacity, long priceCents) {
        return fixtures.event(organizerId, "published", capacity, priceCents);
    }

    public UUID publishedEvent(int capacity) {
        return publishedEvent(fixtures.user("organizer"), capacity, 10_000);
    }

    public Response purchase(Account buyer, UUID eventId, String last4) {
        return buyer.session().post("/api/me/events/" + eventId + "/purchases",
                "{\"cardNumber\":\"" + card(last4) + "\"}");
    }

    public String status(UUID ticketId) {
        return jdbc.queryForObject("select status from tickets where id = ?", String.class, ticketId);
    }

    public int occupied(UUID eventId) {
        return count("select count(*) from tickets where event_id = ? and status in ('pending','confirmed')", eventId);
    }

    public int tickets(UUID eventId) {
        return count("select count(*) from tickets where event_id = ?", eventId);
    }

    public int jobs(UUID eventId) {
        return count("select count(*) from payment_jobs j join tickets t on t.id = j.ticket_id where t.event_id = ?",
                eventId);
    }

    public int capacity(UUID eventId) {
        return count("select capacity from events where id = ?", eventId);
    }

    private int count(String sql, UUID id) {
        Integer n = jdbc.queryForObject(sql, Integer.class, id);
        return n == null ? 0 : n;
    }

    /** Espera o status do ingresso, consultando a cada 25 ms até o prazo. */
    public String awaitStatus(UUID ticketId, String expected, Duration timeout) {
        await(() -> expected.equals(status(ticketId)), timeout, "ingresso " + ticketId + " em " + expected);
        return status(ticketId);
    }

    /** Polling limitado de uma condição observável. */
    public static void await(BooleanSupplier condition, Duration timeout, String what) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        if (!condition.getAsBoolean()) {
            throw new AssertionError("condição não observada em " + timeout + ": " + what);
        }
    }
}
