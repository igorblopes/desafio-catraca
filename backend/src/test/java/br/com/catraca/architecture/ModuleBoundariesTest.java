package br.com.catraca.architecture;

import static br.com.catraca.architecture.ArchitectureRules.MODULES;
import static br.com.catraca.architecture.ArchitectureRules.ROOT;
import static br.com.catraca.architecture.ArchitectureRules.classesIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.abort;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Aplica as regras de {@link ArchitectureRules} ao código de produção.
 *
 * <p>Uma regra cujo escopo ainda não tem classes não é declarada aprovada: o teste é
 * abortado com "PLANNED" (aparece como skipped no relatório JUnit e no resumo dos gates) e
 * passa a ser avaliado sozinho quando a feature criar o código do módulo.
 */
@Tag("architecture")
class ModuleBoundariesTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);
    }

    static Stream<String> modules() {
        return MODULES.stream();
    }

    private static List<String> modulesWithClasses() {
        return MODULES.stream().filter(m -> classesIn(production, ROOT, m) > 0).toList();
    }

    @Test
    @DisplayName("[ARCH-00] o import analisa classes reais de produção e nenhuma classe de teste")
    void importFindsProductionClasses() {
        assertThat(production.stream().map(JavaClass::getName))
                .contains("br.com.catraca.CatracaApplication", "br.com.catraca.shared.seed.SeedRunner")
                .noneMatch(name -> name.startsWith("br.com.catraca.architecture"));
    }

    @Test
    @DisplayName("[ARCH-01] toda classe de produção pertence a um módulo conhecido")
    void everyClassBelongsToAKnownModule() {
        ArchitectureRules.everyClassBelongsToAKnownModule(ROOT).check(production);
    }

    @ParameterizedTest(name = "[ARCH-02] módulo {0} só depende dos módulos permitidos")
    @MethodSource("modules")
    void moduleDependsOnlyOnAllowedModules(String module) {
        if (classesIn(production, ROOT, module) == 0) {
            abort("PLANNED: o módulo '" + module + "' ainda não tem classes; a regra passa a valer quando a feature criar o código.");
        }
        ArchitectureRules.moduleDependsOnlyOnAllowedModules(ROOT, module).check(production);
    }

    @Test
    @DisplayName("[ARCH-03] módulos sem dependências cíclicas")
    void modulesAreFreeOfCycles() {
        List<String> withClasses = modulesWithClasses();
        if (withClasses.size() < 2) {
            abort("PLANNED: só " + withClasses + " tem classes; ciclos exigem pelo menos dois módulos com código.");
        }
        ArchitectureRules.modulesAreFreeOfCycles(ROOT).check(production);
    }

    @Test
    @DisplayName("[ARCH-05] web não acessa persistence")
    void webDoesNotAccessPersistence() {
        ArchitectureRules.webDoesNotAccessPersistence(ROOT).check(production);
    }

    @Test
    @DisplayName("[ARCH-06] escrita de tickets só por TicketLifecycle")
    void ticketWritesOnlyThroughLifecycle() {
        ArchitectureRules.ticketWriteRepositoryOnlyUsedByLifecycle(ROOT).check(production);
    }

    @Test
    @DisplayName("[ARCH-07] JDBC só em persistence")
    void jdbcOnlyInPersistence() {
        ArchitectureRules.jdbcOnlyInPersistence(ROOT).check(production);
    }

    @ParameterizedTest(name = "[ARCH-04] módulo {0} acessa outros módulos só pelo pacote api")
    @MethodSource("modules")
    void moduleUsesOtherModulesOnlyThroughApi(String module) {
        boolean otherBusinessModuleHasClasses = modulesWithClasses().stream()
                .anyMatch(m -> !m.equals(module) && !m.equals("shared"));
        if (classesIn(production, ROOT, module) == 0 || !otherBusinessModuleHasClasses) {
            abort("PLANNED: a regra exige código no módulo '" + module + "' e em outro módulo de negócio.");
        }
        ArchitectureRules.moduleUsesOtherModulesOnlyThroughApi(ROOT, module).check(production);
    }
}
