package TSE.votacion.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** Capas (dominio, casos de uso, infraestructura) y módulos: réplica &lt;- votación &lt;- resultados. */
@AnalyzeClasses(packages = "TSE.votacion", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {
    @ArchTest
    static final ArchRule DOMAIN_IS_PURE = classes().that().resideInAPackage("..domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "TSE.votacion.*.domain..",
                    "TSE.votacion.replica.core.moduleapi..");

    @ArchTest
    static final ArchRule USE_CASES_IGNORE_HTTP_AND_INFRASTRUCTURE = noClasses()
            .that().resideInAPackage("..usecases..core..").should().dependOnClassesThat()
            .resideInAnyPackage("..usecases..http..", "..infrastructure..", "org.springframework.web..",
                    "org.springframework.jdbc..", "org.springframework.data..", "org.springframework.amqp..",
                    "jakarta.persistence..");

    @ArchTest
    static final ArchRule ENDPOINTS_IGNORE_INFRASTRUCTURE = noClasses().that().resideInAPackage("..usecases..http..")
            .should().dependOnClassesThat().resideInAPackage("..infrastructure..");

    @ArchTest
    static final ArchRule REPLICA_KNOWS_NO_OTHER_MODULE = noClasses().that().resideInAPackage("..votacion.replica..")
            .should().dependOnClassesThat().resideInAnyPackage("..votacion.voting..", "..votacion.results..");

    @ArchTest
    static final ArchRule VOTING_USES_ONLY_THE_REPLICA_CONTRACT = noClasses()
            .that().resideInAPackage("..votacion.voting..").should().dependOnClassesThat(
                    resideInAPackage("..votacion.results..").or(resideInAPackage("..votacion.replica..")
                            .and(not(resideInAPackage("..replica.core.moduleapi..")))));

    @ArchTest
    static final ArchRule RESULTS_USE_ONLY_PUBLISHED_CONTRACTS = noClasses()
            .that().resideInAPackage("..votacion.results..").should().dependOnClassesThat(
                    resideInAnyPackage("..votacion.replica..", "..votacion.voting..")
                            .and(not(resideInAnyPackage("..core.moduleapi..", "..replica.core.port.out.."))));

    @ArchTest
    static final ArchRule PLATFORM_IGNORES_THE_BUSINESS = noClasses().that().resideInAPackage("..platform..")
            .should().dependOnClassesThat().resideInAnyPackage("..votacion.replica..", "..votacion.voting..",
                    "..votacion.results..");
}
