package TSE.empadronamiento.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(packages = "TSE.empadronamiento", importOptions = ImportOption.DoNotIncludeTests.class)
class CleanArchitectureTest {
    @ArchTest
    static final ArchRule DOMAIN_IS_PURE = classes().that().resideInAPackage("..empadronamiento.domain..")
            .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "TSE.empadronamiento.domain..");

    @ArchTest
    static final ArchRule USE_CASES_IGNORE_HTTP_AND_INFRASTRUCTURE = noClasses()
            .that().resideInAPackage("..usecases..core..").should().dependOnClassesThat()
            .resideInAnyPackage("..usecases..http..", "..infrastructure..", "org.springframework.web..",
                    "org.springframework.jdbc..", "org.springframework.amqp..");

    @ArchTest
    static final ArchRule PLATFORM_IGNORES_THE_BUSINESS = noClasses().that().resideInAPackage("..platform..")
            .should().dependOnClassesThat().resideInAnyPackage("TSE.empadronamiento.domain..",
                    "TSE.empadronamiento.usecases..", "TSE.empadronamiento.infrastructure..");
}
