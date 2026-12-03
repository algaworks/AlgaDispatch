package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.algaworks.algadispatch.delivery",
    importOptions = ImportOption.DoNotIncludeTests.class)
class OutboxArchitectureTest {

  @ArchTest
  static final ArchRule nothingDependsOnTheOutbox =
      noClasses()
          .that()
          .resideOutsideOfPackage("com.algaworks.algadispatch.delivery.infrastructure.outbox..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("com.algaworks.algadispatch.delivery.infrastructure.outbox..");

  @ArchTest
  static final ArchRule coreDoesNotKnowKafka =
      noClasses()
          .that()
          .resideInAnyPackage("..domain..", "com.algaworks.algadispatch.delivery.application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("org.apache.kafka..", "org.springframework.kafka..");

  @ArchTest
  static final ArchRule onlyPublishersCallTheRecorder =
      noClasses()
          .that()
          .haveSimpleNameNotEndingWith("Publisher")
          .and()
          .doNotHaveSimpleName("OutboxRecorder")
          .should()
          .dependOnClassesThat()
          .haveSimpleName("OutboxRecorder");

  @ArchTest
  static final ArchRule outboxPublishersImplementACorePort =
      classes()
          .that()
          .resideInAPackage("com.algaworks.algadispatch.delivery.infrastructure.outbox..")
          .and()
          .haveSimpleNameEndingWith("Publisher")
          .should()
          .implement(
              DescribedPredicate.describe(
                  "a port declared outside the outbox",
                  (JavaClass port) ->
                      !port.getPackageName()
                          .startsWith("com.algaworks.algadispatch.delivery.infrastructure.outbox")))
          .allowEmptyShould(true);
}
