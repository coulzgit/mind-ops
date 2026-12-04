package com.logops.coreservice.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureTest {

    private static final String[] MODULES = {"com.logops.coreservice", "com.logops.logservice"};

    @Test
    void productionDependenciesPointInwards() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(MODULES);

        assertTrue(production.stream().anyMatch(type ->
                type.getName().equals("com.logops.coreservice.CoreServiceApplication")),
                "The production classes must be imported");
        for (String module : MODULES) {
            domainRule(module).check(production);
            applicationRule(module).check(production);
        }
    }

    @Test
    void rulesRejectInfrastructureAndFrameworkLeaks() {
        String root = "com.logops.archfixtures";
        JavaClasses fixtures = new ClassFileImporter().importPackages(root);

        var domainViolations = domainRule(root).evaluate(fixtures);
        assertTrue(domainViolations.hasViolation());
        String domainReport = domainViolations.getFailureReport().toString();
        assertTrue(domainReport.contains("SpringDependent"));
        assertTrue(domainReport.contains("JpaDependent"));
        assertTrue(domainReport.contains("AdapterDependent"));
        assertTrue(domainReport.contains("SdkDependent"));

        var applicationViolations = applicationRule(root).evaluate(fixtures);
        assertTrue(applicationViolations.hasViolation());
        assertTrue(applicationViolations.getFailureReport().toString().contains("ApplicationLeak"));
    }

    @Test
    void rulesAllowDependenciesTowardsDomain() {
        String root = "com.logops.archfixtures";
        JavaClasses valid = new ClassFileImporter().importClasses(
                com.logops.archfixtures.domain.ValidDomain.class,
                com.logops.archfixtures.application.ValidApplication.class);

        assertFalse(domainRule(root).evaluate(valid).hasViolation());
        assertFalse(applicationRule(root).evaluate(valid).hasViolation());
    }

    private static ArchRule domainRule(String root) {
        return classes().that().resideInAPackage(root + ".domain..")
                .should().onlyDependOnClassesThat().resideInAnyPackage("java..", root + ".domain..")
                .allowEmptyShould(true);
    }

    private static ArchRule applicationRule(String root) {
        return classes().that().resideInAPackage(root + ".application..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(
                        "java..", root + ".domain..", root + ".application..")
                .allowEmptyShould(true);
    }
}
