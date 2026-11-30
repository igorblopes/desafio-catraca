package br.com.catraca.dashboard;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Fronteira somente leitura do módulo {@code dashboard} (TASK-F07-003; TS-F07-003; AC-F07-014;
 * CP-F07-02; F07 spec §28): nenhuma porta de escrita ou lock de outro módulo, nenhum SQL de escrita
 * ou DDL no código do módulo e nenhuma migration da faixa da F07 (sem tabela de agregados).
 */
@Tag("architecture")
class DashboardReadOnlyTest {

    private static final Path MODULE_SOURCES = Path.of("src/main/java/br/com/catraca/dashboard");
    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");

    /**
     * Escrita, DDL ou lock em SQL; e as chamadas de escrita do JdbcClient/JdbcTemplate
     * ({@code update}, {@code batchUpdate}). A transação do serviço é READ ONLY, então o
     * PostgreSQL também recusaria uma escrita em tempo de execução.
     */
    static final Predicate<String> WRITE = Pattern.compile(
            "\\b(insert\\s+into|update\\s+[\\w.]+\\s+set|delete\\s+from|truncate|merge\\s+into"
                    + "|create\\s+(table|index|view|materialized)|alter\\s+table|drop\\s+(table|index|view)"
                    + "|for\\s+(no\\s+key\\s+update|key\\s+share|update|share))\\b"
                    + "|\\.(update|batchUpdate)\\s*\\(",
            Pattern.CASE_INSENSITIVE).asPredicate();

    @Test
    @DisplayName("[TS-F07-003][AC-F07-014] dashboard não usa portas de escrita nem de lock (TicketLifecycle, EventLocks, EventCancellation)")
    void noWritePorts() {
        var classes = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("br.com.catraca.dashboard");
        assertThat(classes).isNotEmpty();
        noClasses().that().resideInAPackage("br.com.catraca.dashboard..")
                .should().dependOnClassesThat().haveSimpleNameEndingWith("Lifecycle")
                .orShould().dependOnClassesThat().haveSimpleName("EventLocks")
                .orShould().dependOnClassesThat().haveSimpleName("EventCancellation")
                .orShould().dependOnClassesThat().haveSimpleNameEndingWith("Repository")
                .as("TS-F07-003: dashboard é somente leitura")
                .check(classes);
    }

    @Test
    @DisplayName("[TS-F07-003][CT-F07-007][AC-F07-014] nenhum SQL de escrita, DDL ou lock no código do dashboard")
    void noWriteSql() throws IOException {
        List<Path> sources = javaSources();
        assertThat(sources).isNotEmpty();
        assertThat(sources.stream().filter(p -> WRITE.test(read(p))).map(Path::toString).toList()).isEmpty();
    }

    @Test
    @DisplayName("[TS-F07-003][CT-F07-007] nenhuma migration da F07 (faixa V7_*): sem tabela de agregados")
    void noDashboardMigration() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            assertThat(files.map(p -> p.getFileName().toString())).noneMatch(n -> n.startsWith("V7_"));
        }
    }

    @Test
    @DisplayName("[TS-F07-003] o padrão detecta escrita, DDL e lock e ignora leitura")
    void patternSelfTest() {
        assertThat(WRITE.test("update tickets set status = 'x'")).isTrue();
        assertThat(WRITE.test("insert into dashboard_totals values (1)")).isTrue();
        assertThat(WRITE.test("create table totals (id int)")).isTrue();
        assertThat(WRITE.test("select 1 from events e for update")).isTrue();
        assertThat(WRITE.test("jdbc.sql(\"...\").update()")).isTrue();
        assertThat(WRITE.test("select count(t.id) filter (where t.status = 'confirmed') from events e left join tickets t"))
                .isFalse();
    }

    private static List<Path> javaSources() throws IOException {
        try (Stream<Path> files = Files.walk(MODULE_SOURCES)) {
            return files.filter(p -> p.toString().endsWith(".java")).toList();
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
}
