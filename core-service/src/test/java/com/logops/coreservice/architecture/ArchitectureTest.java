package com.logops.coreservice.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureTest {

    private static final String[] MODULES = {
            "com.logops.coreservice", "com.logops.logservice", "com.mindops.ragservice"
    };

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

    @Test
    void logUseCasesImplementAnInboundPort() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.logops.logservice");

        inboundPortRule("com.logops.logservice").check(production);
    }

    @Test
    void ragUseCasesImplementAnInboundPort() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.mindops.ragservice");

        inboundPortRule("com.mindops.ragservice").check(production);
    }

    @Test
    void inboundPortRuleRejectsUseCasesWithoutAnInboundPort() {
        String root = "com.logops.archfixtures";
        JavaClasses fixtures = new ClassFileImporter().importPackages(root);
        var violations = inboundPortRule(root).evaluate(fixtures);

        assertTrue(violations.hasViolation());
        assertTrue(violations.getFailureReport().toString().contains("MissingPortUseCase"));
        assertTrue(violations.getFailureReport().toString().contains("WrongPortUseCase"));
        assertFalse(violations.getFailureReport().toString().contains("ValidUseCase"));
    }

    @Test
    void logOutboundPortsHaveThePortSuffix() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("com.logops.logservice");

        outboundPortNamingRule("com.logops.logservice").check(production);
    }

    @Test
    void coreIsCompositionOnlyAndLogServiceDoesNotDependOnIt() {
        JavaClasses production = new ClassFileImporter()
                .withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages(MODULES);

        corePackagesRule("com.logops.coreservice").check(production);
        coreControllersRule("com.logops.coreservice").check(production);
        moduleDependencyRule("com.logops.logservice", "com.logops.coreservice").check(production);
    }

    @Test
    void compositionRulesRejectFunctionalPackagesControllersAndReverseDependencies() {
        JavaClasses fixtures = new ClassFileImporter().importPackages("com.logops.archfixtures");

        assertTrue(corePackagesRule("com.logops.archfixtures").evaluate(fixtures)
                .getFailureReport().toString().contains("ApplicationLeak"));
        String controllerReport = coreControllersRule("com.logops.archfixtures").evaluate(fixtures)
                .getFailureReport().toString();
        assertTrue(controllerReport.contains("FixtureController"));
        assertTrue(controllerReport.contains("FixtureMvcController"));
        assertTrue(moduleDependencyRule("com.logops.archfixtures", "com.logops.coreservice")
                .evaluate(fixtures).getFailureReport().toString().contains("CoreDependencyLeak"));
    }

    @Test
    void outboundPortNamingRuleRejectsInterfacesWithoutThePortSuffix() {
        String root = "com.logops.archfixtures";
        JavaClasses fixtures = new ClassFileImporter().importPackages(root);
        var violations = outboundPortNamingRule(root).evaluate(fixtures);

        assertTrue(violations.hasViolation());
        assertTrue(violations.getFailureReport().toString().contains("MissingSuffix"));
        assertFalse(violations.getFailureReport().toString().contains("ValidOutboundPort"));
    }

    private static ArchRule outboundPortNamingRule(String root) {
        return classes().that().areInterfaces()
                .and().resideInAPackage(root + ".application.port.out..")
                .should().haveSimpleNameEndingWith("Port");
    }

    private static ArchRule corePackagesRule(String root) {
        return noClasses().that().resideInAPackage(root + "..")
                .should().resideInAnyPackage(root + ".domain..", root + ".application..", root + ".presentation..");
    }

    private static ArchRule coreControllersRule(String root) {
        return noClasses().that().resideInAPackage(root + "..")
                .should().beAnnotatedWith(Controller.class)
                .orShould().beAnnotatedWith(RestController.class);
    }

    private static ArchRule moduleDependencyRule(String source, String target) {
        return noClasses().that().resideInAPackage(source + "..")
                .should().dependOnClassesThat().resideInAPackage(target + "..");
    }

    private static ArchRule inboundPortRule(String root) {
        var inboundPort = new DescribedPredicate<JavaClass>("an inbound port") {
            @Override
            public boolean test(JavaClass type) {
                return type.isInterface()
                        && type.getPackageName().equals(root + ".application.port.in");
            }
        };
        return classes().that().resideInAPackage(root + ".application.usecase..")
                .and().areTopLevelClasses()
                .and().areNotInterfaces()
                .and().doNotHaveModifier(JavaModifier.ABSTRACT)
                .should().implement(inboundPort);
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
