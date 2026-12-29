package com.shopstack;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

/**
 * Generates living module documentation (PlantUML/canvas). Separated from structural
 * guardrails.
 */
@DisplayName("Shop Module Documentation")
class ShopModuleDocumentationTest {

	private static final ApplicationModules MODULES = ApplicationModules.of(ShopApplication.class);

	@Test
	void writesModuleDocumentation() {
		new Documenter(MODULES).writeDocumentation()
			.writeModulesAsPlantUml()
			.writeIndividualModulesAsPlantUml()
			.writeModuleCanvases()
			.writeAggregatingDocument();
		assertThat(MODULES.stream().count()).isPositive();
	}

}