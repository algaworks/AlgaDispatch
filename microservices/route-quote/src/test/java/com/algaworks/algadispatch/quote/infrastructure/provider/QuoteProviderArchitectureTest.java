package com.algaworks.algadispatch.quote.infrastructure.provider;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(
    packages = "com.algaworks.algadispatch.quote",
    importOptions = ImportOption.DoNotIncludeTests.class)
class QuoteProviderArchitectureTest {
  @ArchTest
  static final ArchRule APPLICATION_USES_ITS_OWN_PORTS =
      noClasses()
          .that()
          .resideInAPackage("..application..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage(
              "..infrastructure..",
              "..presentation..",
              "org.springframework.web..",
              "org.springframework.http..");

  @ArchTest
  static final ArchRule PROVIDER_CONTRACT_STAYS_LOCAL =
      noClasses()
          .that()
          .resideOutsideOfPackage("..infrastructure.provider")
          .should()
          .dependOnClassesThat()
          .haveSimpleName("QuoteProviderApiClient")
          .orShould()
          .dependOnClassesThat()
          .haveSimpleName("QuoteProviderRequest")
          .orShould()
          .dependOnClassesThat()
          .haveSimpleName("QuoteProviderResponse");
}
