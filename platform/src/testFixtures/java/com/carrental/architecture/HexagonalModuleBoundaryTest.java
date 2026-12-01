package com.carrental.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

/**
 * The boundaries every context module keeps: {@code domain} declares the inbound and outbound ports, the module's
 * {@code infrastructure} implements them, and {@code composition} wires the two.
 */
public abstract class HexagonalModuleBoundaryTest {

    private final String modulePackage;
    private final JavaClasses classes;

    protected HexagonalModuleBoundaryTest(String modulePackage) {
        this.modulePackage = modulePackage;
        this.classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(modulePackage);
    }

    @Test
    void domainDoesNotDependOnInfrastructure() {
        noClasses().that().resideInAPackage(modulePackage + ".domain..")
                .should().dependOnClassesThat().resideInAPackage(modulePackage + ".infrastructure..")
                .check(classes);
    }

    @Test
    void domainDoesNotDependOnComposition() {
        noClasses().that().resideInAPackage(modulePackage + ".domain..")
                .should().dependOnClassesThat().resideInAPackage(modulePackage + ".composition..")
                .check(classes);
    }

    @Test
    void moduleIsFreeOfPackageCycles() {
        slices().matching(modulePackage + ".(*)..").should().beFreeOfCycles().check(classes);
    }

    @Test
    void portsAreInterfaces() {
        classes().that().resideInAPackage(modulePackage + ".domain.port..").and().areTopLevelClasses()
                .should().beInterfaces()
                .allowEmptyShould(true)
                .check(classes);
    }
}
