package com.shopstack;

import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Architectural guard: fails the build if a module uses another module's internals or if a
 * dependency cycle appears. This is the cheapest and most valuable test in the project.
 */
@Order(1)
class ShopModularityTests {

  private static final ApplicationModules MODULES = ApplicationModules.of(ShopApplication.class);

  @Test
  void verifiesModuleStructure() {
    MODULES.verify();
  }

  @Test
  void writesModuleDocumentationForLearning() {
    new Documenter(MODULES).writeDocumentation().writeModulesAsPlantUml();
  }
}
