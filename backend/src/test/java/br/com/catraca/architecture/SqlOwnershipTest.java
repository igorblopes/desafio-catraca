package br.com.catraca.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Complemento textual do ArchUnit (testing-strategy §7): o SQL fica em textos, que o bytecode
 * não revela por módulo. Confere no código-fonte quem escreve em {@code tickets} e quem trava
 * {@code events}.
 */
@Tag("architecture")
class SqlOwnershipTest {

    private static final Path SOURCES = Path.of("src/main/java");

    @Test
    @DisplayName("[ARCH-08] escrita em tickets só no repositório usado por TicketLifecycle")
    void ticketWritesHaveOneOwner() throws IOException {
        assertThat(filesMatching(SqlRules.TICKET_WRITE)).containsExactly("TicketWriteRepository.java");
    }

    @Test
    @DisplayName("[ARCH-09] lock de events só em EventLocks")
    void eventLocksHaveOneOwner() throws IOException {
        assertThat(filesMatching(SqlRules.EVENT_LOCK)).containsExactly("JdbcEventLocks.java");
    }

    @Test
    @DisplayName("[ARCH-SELF-09] os padrões detectam escrita e lock indevidos e ignoram leitura")
    void patternsDetectViolations() {
        assertThat(SqlRules.TICKET_WRITE.test("jdbc.sql(\"UPDATE tickets SET status = 'x'\")")).isTrue();
        assertThat(SqlRules.TICKET_WRITE.test("insert\n into  tickets (id)")).isTrue();
        assertThat(SqlRules.TICKET_WRITE.test("delete from public.tickets")).isTrue();
        assertThat(SqlRules.TICKET_WRITE.test("select count(*) from tickets")).isFalse();
        assertThat(SqlRules.EVENT_LOCK.test("select * from events where id = ? for update")).isTrue();
        assertThat(SqlRules.EVENT_LOCK.test("\"select 1 from events\" + \" FOR NO KEY UPDATE\"")).isTrue();
        assertThat(SqlRules.EVENT_LOCK.test("select * from payment_jobs for update skip locked")).isFalse();
    }

    private static List<String> filesMatching(java.util.function.Predicate<String> rule) throws IOException {
        try (Stream<Path> files = Files.walk(SOURCES)) {
            List<Path> java = files.filter(p -> p.toString().endsWith(".java")).toList();
            assertThat(java).as("código-fonte disponível para a varredura").isNotEmpty();
            return java.stream()
                    .filter(p -> rule.test(read(p)))
                    .map(p -> p.getFileName().toString())
                    .sorted()
                    .toList();
        }
    }

    private static String read(Path file) {
        try {
            // Comentários não são SQL executado.
            return Files.readString(file, StandardCharsets.UTF_8)
                    .replaceAll("(?s)/\\*.*?\\*/", " ")
                    .replaceAll("(?m)//.*$", " ");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Padrões das regras ARCH-08 e ARCH-09. */
    static final class SqlRules {

        static final java.util.function.Predicate<String> TICKET_WRITE = Pattern.compile(
                "\\b(update|insert\\s+into|delete\\s+from|truncate(\\s+table)?)\\s+(public\\.)?tickets\\b",
                Pattern.CASE_INSENSITIVE).asPredicate();

        private static final Pattern LOCK = Pattern.compile(
                "\\bfor\\s+(no\\s+key\\s+update|key\\s+share|update|share)\\b", Pattern.CASE_INSENSITIVE);
        private static final Pattern EVENTS = Pattern.compile(
                "\\b(from|join|update)\\s+(public\\.)?events\\b", Pattern.CASE_INSENSITIVE);

        static final java.util.function.Predicate<String> EVENT_LOCK =
                text -> LOCK.matcher(text).find() && EVENTS.matcher(text).find();

        private SqlRules() {
        }
    }
}
