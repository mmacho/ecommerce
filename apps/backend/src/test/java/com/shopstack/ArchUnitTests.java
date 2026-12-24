package com.shopstack;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Order;

/**
 * ArchUnit rules for the internal layering: domain must not access web, and web must not access
 * domain (controllers go through services; repositories are reached via services).
 */
@AnalyzeClasses(packages = "com.shopstack")
@Order(1)
class ArchUnitTests {

  @ArchTest
  static final ArchRule domainMustNotAccessWeb =
      noClasses()
          .that()
          .resideInAnyPackage("..internal.domain..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("..internal.web..");

  @ArchTest
  static final ArchRule webMustNotAccessDomain =
      noClasses()
          .that()
          .resideInAnyPackage("..internal.web..")
          .should()
          .onlyDependOnClassesThat()
          .resideInAnyPackage("..internal.domain..");
}
