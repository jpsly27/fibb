package org.fibb.adapters;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Règles de l'architecture hexagonale : adapters -> domain, jamais l'inverse ; les contrôleurs ne passent que par
 * les ports d'entrée du domaine.
 */
@AnalyzeClasses(packages = "org.fibb", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

    @ArchTest
    static final ArchRule le_domaine_ne_depend_pas_des_adaptateurs = noClasses()
            .that().resideInAPackage("org.fibb.domain..")
            .should().dependOnClassesThat().resideInAPackage("org.fibb.adapters..");

    @ArchTest
    static final ArchRule le_domaine_ne_depend_pas_des_frameworks = noClasses()
            .that().resideInAPackage("org.fibb.domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework..", "jakarta..", "lombok..", "tools.jackson..", "java.sql..");

    @ArchTest
    static final ArchRule les_controleurs_passent_par_les_ports = noClasses()
            .that().resideInAPackage("org.fibb.adapters.driver..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.fibb.adapters.driven..", "org.fibb.adapters.imports..", "org.fibb.domain.services..",
                    "org.springframework.jdbc..");
}
