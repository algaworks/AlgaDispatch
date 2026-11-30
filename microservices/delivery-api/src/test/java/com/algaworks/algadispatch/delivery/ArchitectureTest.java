package com.algaworks.algadispatch.delivery;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

class ArchitectureTest {
  @Test
  void dependenciesPointInwards() {
    var classes = new ClassFileImporter().importPackages("com.algaworks.algadispatch.delivery");
    noClasses()
        .that()
        .resideInAPackage("..domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("..application..", "..infrastructure..", "..presentation..")
        .check(classes);
    noClasses()
        .that()
        .resideInAPackage("..application..query..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("..domain..")
        .check(classes);
    noClasses()
        .that()
        .resideInAPackage("..presentation..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("..domain..", "..infrastructure..")
        .check(classes);
    noClasses()
        .that()
        .resideInAPackage("..infrastructure..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("..presentation..")
        .check(classes);
  }
}
