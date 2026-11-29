package br.com.catraca.architecture;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;

/**
 * Prova negativa das regras de arquitetura: cada regra é aplicada a fixtures pequenas
 * (pacote {@code architecture.fixtures}) que a violam de propósito, e precisa falhar. Sem
 * isso, uma regra escrita errado poderia "passar" para sempre sem verificar nada.
 */
@Tag("architecture")
class ArchitectureRulesSelfTest {

    private static final String FIXTURES = "br.com.catraca.architecture.fixtures.";

    private static JavaClasses fixture(String name) {
        return new ClassFileImporter().importPackages(FIXTURES + name);
    }

    @Test
    @DisplayName("[ARCH-SELF-01] código que respeita a arquitetura passa em todas as regras")
    void compliantFixturePasses() {
        String root = FIXTURES + "compliant";
        JavaClasses classes = fixture("compliant");
        assertThatCode(() -> {
            ArchitectureRules.everyClassBelongsToAKnownModule(root).check(classes);
            ArchitectureRules.moduleDependsOnlyOnAllowedModules(root, "shared").check(classes);
            ArchitectureRules.moduleDependsOnlyOnAllowedModules(root, "tickets").check(classes);
            ArchitectureRules.modulesAreFreeOfCycles(root).check(classes);
            ArchitectureRules.moduleUsesOtherModulesOnlyThroughApi(root, "tickets").check(classes);
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("[ARCH-SELF-02] ARCH-02 detecta shared dependendo de um módulo de negócio")
    void forbiddenDependencyIsDetected() {
        String root = FIXTURES + "violating";
        assertThatThrownBy(() -> ArchitectureRules.moduleDependsOnlyOnAllowedModules(root, "shared").check(fixture("violating")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("SharedHelper")
                .hasMessageContaining("EventThing");
    }

    @Test
    @DisplayName("[ARCH-SELF-03] ARCH-03 detecta ciclo entre módulos")
    void cycleIsDetected() {
        String root = FIXTURES + "cyclic";
        assertThatThrownBy(() -> ArchitectureRules.modulesAreFreeOfCycles(root).check(fixture("cyclic")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("Cycle");
    }

    @Test
    @DisplayName("[ARCH-SELF-04] ARCH-01 detecta pacote fora dos módulos conhecidos")
    void unknownModuleIsDetected() {
        String root = FIXTURES + "unknown";
        assertThatThrownBy(() -> ArchitectureRules.everyClassBelongsToAKnownModule(root).check(fixture("unknown")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("BillingThing");
    }

    @Test
    @DisplayName("[ARCH-SELF-05] ARCH-04 detecta acesso a classe interna de outro módulo")
    void internalAccessIsDetected() {
        String root = FIXTURES + "internalaccess";
        assertThatThrownBy(() -> ArchitectureRules.moduleUsesOtherModulesOnlyThroughApi(root, "checkin").check(fixture("internalaccess")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("TicketRepository");
    }

    @Test
    @DisplayName("[ARCH-SELF-07] ARCH-05 e ARCH-07 detectam web acessando persistence e JDBC fora dela")
    void layerViolationsAreDetected() {
        String root = FIXTURES + "layers";
        assertThatThrownBy(() -> ArchitectureRules.webDoesNotAccessPersistence(root).check(fixture("layers")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("EventController");
        assertThatThrownBy(() -> ArchitectureRules.jdbcOnlyInPersistence(root).check(fixture("layers")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("TicketController");
    }

    @Test
    @DisplayName("[ARCH-SELF-08] ARCH-06 detecta outro módulo usando o repositório de escrita")
    void ticketWriteShortcutIsDetected() {
        String root = FIXTURES + "layers";
        assertThatThrownBy(() -> ArchitectureRules.ticketWriteRepositoryOnlyUsedByLifecycle(root).check(fixture("layers")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("CheckInShortcut");
    }

    @Test
    @DisplayName("[ARCH-SELF-06] regra cujo escopo só tem package-info falha em vez de passar vazia")
    void emptyScopeFails() {
        String root = FIXTURES + "compliant";
        assertThatThrownBy(() -> ArchitectureRules.moduleDependsOnlyOnAllowedModules(root, "dashboard").check(fixture("compliant")))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("failOnEmptyShould");
    }
}
