package br.com.catraca.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Regras de arquitetura do monólito modular (ADR-001, ADR-009; architecture.md §10;
 * diagrams.md §4). Cada regra recebe o pacote raiz para poder ser aplicada também às
 * fixtures de {@link ArchitectureRulesSelfTest}, que provam que ela detecta violações.
 *
 * <p>As classes {@code package-info} (geradas pelo javac para todo pacote documentado) não
 * contam como código: sem esse filtro, os módulos vazios do Passo 05 "passariam" nas regras
 * sem nada ter sido verificado.
 *
 * <p>Nenhuma regra usa {@code allowEmptyShould(true)}: uma regra sem classes para analisar
 * falha ({@code archunit.properties}: {@code archRule.failOnEmptyShould=true}). Por isso os
 * testes só aplicam cada regra quando há classes reais no escopo; nos demais casos o teste
 * é abortado com o motivo "PLANNED", visível como "skipped" no relatório.
 */
public final class ArchitectureRules {

    public static final String ROOT = "br.com.catraca";

    /** Módulos de architecture.md §10, na ordem do documento. */
    public static final List<String> MODULES = List.of(
            "shared", "identity", "events", "tickets", "payments",
            "partnerapi", "checkin", "cancellation", "dashboard");

    /** Coluna "Pode depender de" de architecture.md §10 (grafo permitido de diagrams.md §4). */
    public static final Map<String, Set<String>> ALLOWED_DEPENDENCIES = allowed();

    private ArchitectureRules() {
    }

    private static Map<String, Set<String>> allowed() {
        Map<String, Set<String>> map = new LinkedHashMap<>();
        map.put("shared", Set.of());
        map.put("identity", Set.of("shared"));
        map.put("events", Set.of("identity", "shared"));
        map.put("tickets", Set.of("events", "identity", "shared"));
        map.put("payments", Set.of("tickets", "events", "shared"));
        map.put("partnerapi", Set.of("identity", "events", "tickets", "shared"));
        map.put("checkin", Set.of("events", "tickets", "identity", "shared"));
        map.put("cancellation", Set.of("events", "tickets", "identity", "shared"));
        map.put("dashboard", Set.of("events", "identity", "shared"));
        return Map.copyOf(map);
    }

    static String modulePackage(String root, String module) {
        return root + "." + module + "..";
    }

    /** {@code package-info} não é código: o javac gera a classe só para carregar o Javadoc. */
    static final String PACKAGE_INFO = "package-info";

    /** Quantidade de classes reais (sem {@code package-info}) que pertencem ao módulo. */
    static long classesIn(JavaClasses classes, String root, String module) {
        DescribedPredicate<JavaClass> inModule = resideInAPackage(modulePackage(root, module));
        return classes.stream().filter(inModule::test).filter(c -> !PACKAGE_INFO.equals(c.getSimpleName())).count();
    }

    /**
     * ARCH-01: toda classe abaixo do pacote raiz pertence a um dos módulos conhecidos (só a
     * classe de inicialização fica no próprio pacote raiz).
     */
    public static ArchRule everyClassBelongsToAKnownModule(String root) {
        String[] modules = MODULES.stream().map(m -> modulePackage(root, m)).toArray(String[]::new);
        return classes().that().resideInAPackage(root + "..").and().resideOutsideOfPackage(root)
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().resideInAnyPackage(modules)
                .as("ARCH-01: toda classe pertence a um módulo de architecture.md §10")
                .because("um novo pacote de primeiro nível muda a arquitetura e exige ADR");
    }

    /** ARCH-02: o módulo só depende dos módulos permitidos (architecture.md §10). */
    public static ArchRule moduleDependsOnlyOnAllowedModules(String root, String module) {
        Set<String> allowed = ALLOWED_DEPENDENCIES.get(module);
        String[] forbidden = MODULES.stream()
                .filter(m -> !m.equals(module) && !allowed.contains(m))
                .map(m -> modulePackage(root, m))
                .toArray(String[]::new);
        return noClasses().that().resideInAPackage(modulePackage(root, module))
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().dependOnClassesThat().resideInAnyPackage(forbidden)
                .as("ARCH-02[" + module + "]: só depende de " + (allowed.isEmpty() ? "nenhum módulo" : allowed));
    }

    /** ARCH-05: controladores não acessam persistência (controllers finos). */
    public static ArchRule webDoesNotAccessPersistence(String root) {
        return noClasses().that().resideInAPackage(root + ".*.web..")
                .should().dependOnClassesThat().resideInAPackage(root + ".*.persistence..")
                .as("ARCH-05: web não acessa persistence");
    }

    /** ARCH-06: o repositório de escrita de ingressos só é usado por {@code tickets.application}. */
    public static ArchRule ticketWriteRepositoryOnlyUsedByLifecycle(String root) {
        return classes().that().resideInAPackage(root + ".tickets.persistence..")
                .and().haveSimpleName("TicketWriteRepository")
                .should().onlyHaveDependentClassesThat().resideInAnyPackage(
                        root + ".tickets.application..", root + ".tickets.persistence..")
                .as("ARCH-06: escrita de tickets só por TicketLifecycle");
    }

    /** ARCH-07: SQL e JDBC ficam só nos pacotes {@code persistence}. */
    public static ArchRule jdbcOnlyInPersistence(String root) {
        return noClasses().that().resideInAPackage(root + "..")
                .and().resideOutsideOfPackage(root + ".*.persistence..")
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework.jdbc..", "java.sql..",
                        "javax.sql..")
                .as("ARCH-07: JDBC só em persistence");
    }

    /** ARCH-03: não há ciclos entre módulos. */
    public static ArchRule modulesAreFreeOfCycles(String root) {
        return slices().matching(root + ".(*)..").namingSlices("$1")
                .should().beFreeOfCycles()
                .as("ARCH-03: módulos sem dependências cíclicas");
    }

    /**
     * ARCH-04: um módulo só usa outro módulo de negócio pelo pacote {@code api} dele
     * (architecture.md §10, "Colaboração sem acesso a dados internos"). {@code shared} é a
     * base comum e fica fora desta regra.
     */
    public static ArchRule moduleUsesOtherModulesOnlyThroughApi(String root, String module) {
        DescribedPredicate<JavaClass> internalsOfOthers = MODULES.stream()
                .filter(m -> !m.equals(module) && !m.equals("shared"))
                .map(m -> resideInAPackage(modulePackage(root, m))
                        .and(not(resideInAPackage(root + "." + m + ".api.."))))
                .reduce((a, b) -> a.or(b))
                .orElseThrow()
                .as("classes internas (fora de api) de outros módulos");
        return noClasses().that().resideInAPackage(modulePackage(root, module))
                .and().doNotHaveSimpleName(PACKAGE_INFO)
                .should().dependOnClassesThat(internalsOfOthers)
                .as("ARCH-04[" + module + "]: acessa outros módulos só pelo pacote api");
    }
}
