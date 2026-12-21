package TSE.GT.architecture;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleBoundaryTest {
    private static final Set<String> BUSINESS_MODULES = Set.of("gestion", "electorado", "voting", "results");
    private static final Map<String, Set<String>> ALLOWED_DEPENDENCIES = Map.of(
            "gestion", Set.of("electorado"),
            "electorado", Set.of(),
            "voting", Set.of("gestion", "electorado"),
            "results", Set.of("gestion", "electorado", "voting"));

    private final JavaClasses productionClasses = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("TSE.GT");

    @Test
    void moduleBoundaryPackagesAreDeclared() {
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        for (String packagePath : Set.of(
                "gestion", "electorado", "voting", "results",
                "gestion/core/moduleapi", "gestion/core/port/out",
                "electorado/core/moduleapi", "electorado/core/port/out",
                "voting/core/moduleapi", "voting/core/port/out",
                "results/core/moduleapi", "results/core/port/out",
                "composition", "platform", "configuration")) {
            assertNotNull(classLoader.getResource("TSE/GT/" + packagePath + "/package-info.class"),
                    () -> "Missing package boundary: " + packagePath);
        }
    }

    @Test
    void businessModulesShareTheSameLayeredStructure() {
        for (String module : BUSINESS_MODULES) {
            for (String packageName : Set.of(
                    "TSE.GT." + module + ".domain",
                    "TSE.GT." + module + ".core.moduleapi",
                    "TSE.GT." + module + ".core.port.out",
                    "TSE.GT." + module + ".infrastructure.persistence")) {
                assertTrue(productionClasses.stream().anyMatch(type ->
                                type.getPackageName().equals(packageName)
                                        || type.getPackageName().startsWith(packageName + ".")),
                        () -> module + " is missing its " + packageName + " layer");
            }
        }

        Set<String> httpPackages = new HashSet<>();
        for (JavaClass type : productionClasses) {
            String packageName = type.getPackageName();
            if (packageName.matches("TSE\\.GT\\.(gestion|electorado|voting|results)\\.usecases\\..*\\.http")) {
                httpPackages.add(packageName);
            }
        }
        for (String httpPackage : httpPackages) {
            String corePackage = httpPackage.substring(0, httpPackage.length() - ".http".length()) + ".core";
            assertTrue(productionClasses.stream().anyMatch(type ->
                            type.getPackageName().equals(corePackage)
                                    || type.getPackageName().startsWith(corePackage + ".")),
                    () -> httpPackage + " must have a matching core slice");
        }
    }

    @Test
    void domainDoesNotDependOnFrameworkOrPersistenceDetails() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT..domain..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "jakarta.validation..");

        rule.check(productionClasses);
    }

    @Test
    void electoradoModuleApiDoesNotDependOnFrameworks() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.electorado.core.moduleapi..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "jakarta.validation..");

        rule.check(productionClasses);
    }

    @Test
    void gestionModuleApiDoesNotDependOnFrameworks() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.gestion.core.moduleapi..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "jakarta.validation..");

        rule.check(productionClasses);
    }

    @Test
    void votingModuleApiDoesNotDependOnFrameworksOrVotingDomain() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.voting.core.moduleapi..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "jakarta.validation..",
                        "TSE.GT.voting.domain..");

        rule.check(productionClasses);
    }

    @Test
    void votingUseCaseCoreDoesNotDependOnHttpModels() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.voting.usecases..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("TSE.GT.voting.usecases..http..");

        rule.check(productionClasses);
    }

    @Test
    void resultsUseCaseCoreDoesNotDependOnHttpModels() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.results.usecases..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("TSE.GT.results.usecases..http..");

        rule.check(productionClasses);
    }

    @Test
    void allUseCaseCorePackagesAreIndependentOfHttpAndInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT..usecases..core..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "TSE.GT..usecases..http..",
                        "org.springframework.web..",
                        "jakarta.validation..",
                        "jakarta.persistence..",
                        "org.springframework.data..",
                        "TSE.GT..infrastructure..");

        rule.check(productionClasses);
    }

    @Test
    void useCaseHttpPackagesDoNotDependOnRepositoriesOrInfrastructure() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT..usecases..http..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("TSE.GT..infrastructure..");

        rule.check(productionClasses);

        for (JavaClass source : productionClasses) {
            if (!source.getPackageName().matches("TSE\\.GT\\.(gestion|electorado|voting|results)\\.usecases\\..*\\.http(\\..*)?")) {
                continue;
            }
            for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                assertFalse(dependency.getTargetClass().getSimpleName().endsWith("Repository"),
                        () -> source.getPackageName() + " must not depend on a repository"
                                + " (dependency: " + dependency + ")");
            }
        }
    }

    @Test
    void businessModuleDependenciesMatchTheAcyclicGraph() {
        Map<String, Set<String>> dependencies = new HashMap<>();
        BUSINESS_MODULES.forEach(module -> dependencies.put(module, new HashSet<>()));

        for (JavaClass source : productionClasses) {
            String sourceModule = businessModule(source.getPackageName());
            if (sourceModule == null) {
                continue;
            }
            for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                String targetModule = businessModule(dependency.getTargetClass().getPackageName());
                if (targetModule != null && !sourceModule.equals(targetModule)) {
                    dependencies.get(sourceModule).add(targetModule);
                    assertTrue(ALLOWED_DEPENDENCIES.get(sourceModule).contains(targetModule),
                            () -> sourceModule + " must not depend on " + targetModule
                                    + " (dependency: " + dependency + ")");
                }
            }
        }

        assertAcyclic(dependencies);
    }

    @Test
    void otherModulesUseOnlyElectoradoModuleApi() {
        for (JavaClass source : productionClasses) {
            String sourceModule = businessModule(source.getPackageName());
            if (sourceModule == null || sourceModule.equals("electorado")) {
                continue;
            }
            for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                String targetModule = businessModule(dependency.getTargetClass().getPackageName());
                if ("electorado".equals(targetModule)) {
                    assertTrue(dependency.getTargetClass().getPackageName()
                                    .startsWith("TSE.GT.electorado.core.moduleapi"),
                            () -> source.getPackageName() + " must use electorado.core.moduleapi"
                                    + " (dependency: " + dependency + ")");
                }
            }
        }

        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.(identity|renap|registration)(\\..*)?")),
                "Legacy electorado packages must be empty after phase 2");
    }

    @Test
    void otherModulesUseOnlyGestionPublicContracts() {
        for (JavaClass source : productionClasses) {
            String sourceModule = businessModule(source.getPackageName());
            if (sourceModule == null || sourceModule.equals("gestion")) {
                continue;
            }
            for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                String targetModule = businessModule(dependency.getTargetClass().getPackageName());
                if ("gestion".equals(targetModule)) {
                    assertTrue(dependency.getTargetClass().getPackageName()
                                    .startsWith("TSE.GT.gestion.core.moduleapi")
                            || dependency.getTargetClass().getName()
                            .equals("TSE.GT.gestion.core.port.out.TallyPort"),
                            () -> source.getPackageName() + " must use gestion.core.moduleapi"
                                    + " or an explicit gestion output port"
                                    + " (dependency: " + dependency + ")");
                }
            }
        }

        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.(elections|venues|parties|candidacies)(\\..*)?")),
                "Legacy gestion packages must be empty after phase 3");
    }

    @Test
    void otherModulesUseOnlyVotingModuleApi() {
        for (JavaClass source : productionClasses) {
            String sourceModule = businessModule(source.getPackageName());
            if (sourceModule == null || sourceModule.equals("voting")) {
                continue;
            }
            for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
                String targetModule = businessModule(dependency.getTargetClass().getPackageName());
                if ("voting".equals(targetModule)) {
                    assertTrue(dependency.getTargetClass().getPackageName()
                                    .startsWith("TSE.GT.voting.core.moduleapi"),
                            () -> source.getPackageName() + " must use voting.core.moduleapi"
                                    + " (dependency: " + dependency + ")");
                }
            }
        }

        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.voting\\.(api|features)(\\..*)?")),
                "Legacy voting packages must be empty after phase 4");
    }

    @Test
    void resultsPublicContractsAndLegacyPackagesAreComplete() {
        ArchRule moduleApiRule = noClasses()
                .that().resideInAnyPackage("TSE.GT.results.core.moduleapi..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("org.springframework..", "jakarta.persistence..", "jakarta.validation..",
                        "TSE.GT.results.domain..");
        moduleApiRule.check(productionClasses);

        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.results\\.(api|features)(\\..*)?")),
                "Legacy results packages must be empty after phase 5");
    }

    @Test
    void supportAndCompositionBoundariesAreComplete() {
        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.(files|notifications|shared)(\\..*)?")),
                "Legacy support packages must be under TSE.GT.platform");

        assertTrue(productionClasses.stream().noneMatch(type ->
                        type.getPackageName().matches("TSE\\.GT\\.(candidacies|elections|identity|parties|registration|renap|venues|config)(\\..*)?")),
                "Legacy business/configuration packages must be empty");

        ArchRule compositionRule = noClasses()
                .that().resideInAnyPackage("TSE.GT.composition..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "TSE.GT.gestion.domain..",
                        "TSE.GT.electorado.domain..",
                        "TSE.GT.voting.domain..",
                        "TSE.GT.results.domain..");
        compositionRule.check(productionClasses);
    }

    @Test
    void businessModulesUseOnlyThePublicApiOfFiles() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.gestion..", "TSE.GT.electorado..", "TSE.GT.voting..", "TSE.GT.results..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("TSE.GT.platform.files.domain..", "TSE.GT.platform.files.infrastructure..",
                        "TSE.GT.platform.notifications.domain..", "TSE.GT.platform.notifications.infrastructure..");

        rule.check(productionClasses);
    }

    @Test
    void platformDoesNotDependOnBusinessModules() {
        ArchRule rule = noClasses()
                .that().resideInAnyPackage("TSE.GT.platform..")
                .should().dependOnClassesThat()
                .resideInAnyPackage("TSE.GT.gestion..", "TSE.GT.electorado..", "TSE.GT.voting..", "TSE.GT.results..");

        rule.check(productionClasses);
    }

    /** REPR: cada endpoint responde con su propio modelo, nunca con el objeto de dominio. */
    @Test
    void endpointsDoNotReturnDomainObjects() {
        for (JavaClass endpoint : productionClasses) {
            if (!endpoint.getSimpleName().endsWith("Endpoint")) {
                continue;
            }
            for (var method : endpoint.getMethods()) {
                if (!method.getModifiers().contains(JavaModifier.PUBLIC)) {
                    continue;
                }
                for (JavaClass returned : method.getReturnType().getAllInvolvedRawTypes()) {
                    assertFalse(returned.getPackageName().matches("TSE\\.GT\\..*\\.domain(\\..*)?"),
                            () -> method.getFullName() + " must not return " + returned.getName());
                }
            }
        }
    }

    private static String businessModule(String packageName) {
        String[] parts = packageName.split("\\.");
        if (parts.length < 3 || !parts[0].equals("TSE") || !parts[1].equals("GT")) {
            return null;
        }

        String root = parts[2];
        return switch (root) {
            case "gestion" -> "gestion";
            case "electorado" -> "electorado";
            case "voting" -> "voting";
            case "results" -> "results";
            default -> null;
        };
    }

    private static void assertAcyclic(Map<String, Set<String>> dependencies) {
        Set<String> visited = new HashSet<>();
        Set<String> active = new HashSet<>();
        for (String module : dependencies.keySet()) {
            assertFalse(hasCycle(module, dependencies, visited, active),
                    () -> "Business module dependency cycle detected: " + dependencies);
        }
    }

    private static boolean hasCycle(String module, Map<String, Set<String>> dependencies,
                                    Set<String> visited, Set<String> active) {
        if (active.contains(module)) {
            return true;
        }
        if (!visited.add(module)) {
            return false;
        }

        active.add(module);
        for (String dependency : dependencies.getOrDefault(module, Set.of())) {
            if (hasCycle(dependency, dependencies, visited, active)) {
                return true;
            }
        }
        active.remove(module);
        return false;
    }
}
