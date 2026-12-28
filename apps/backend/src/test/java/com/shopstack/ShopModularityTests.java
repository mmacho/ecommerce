package com.shopstack;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Architectural guard: fails the build if module boundaries/dependencies drift.
 */
@DisplayName("Shop Modularity Tests")
class ShopModularityTests {

	private static final ApplicationModules MODULES = ApplicationModules.of(ShopApplication.class);

	@Test
	void verifiesModuleStructure() {
		MODULES.verify();
	}

	@Test
	void exposesExpectedModules() {
		assertThat(MODULES.stream().map(module -> module.getIdentifier().toString()))
			.containsExactlyInAnyOrder("catalog", "cart", "identity", "notifications", "orders", "payments", "shared");
	}

	@Test
	void enforcesExpectedModuleDependencies() {
		assertThat(dependenciesOf("shared")).isEmpty();
		assertThat(dependenciesOf("catalog")).containsExactlyInAnyOrder("shared");
		assertThat(dependenciesOf("identity")).containsExactlyInAnyOrder("shared");
		assertThat(dependenciesOf("payments")).containsExactlyInAnyOrder("shared");
		assertThat(dependenciesOf("cart")).containsExactlyInAnyOrder("catalog", "shared");
		assertThat(dependenciesOf("orders")).containsExactlyInAnyOrder("catalog", "payments", "shared");
		assertThat(dependenciesOf("notifications")).containsExactlyInAnyOrder("orders", "payments", "shared");
	}

	@Test
	void ownsPublicEventsInPublishingModules() {
		assertThat(MODULES.getModuleByType(OrderCreatedEvent.class))
			.hasValueSatisfying(module -> assertThat(module.getIdentifier().toString()).isEqualTo("orders"));
		assertThat(MODULES.getModuleByType(PaymentSucceededEvent.class))
			.hasValueSatisfying(module -> assertThat(module.getIdentifier().toString()).isEqualTo("payments"));
		assertThat(MODULES.getModuleByType(PaymentFailedEvent.class))
			.hasValueSatisfying(module -> assertThat(module.getIdentifier().toString()).isEqualTo("payments"));
	}

	private static List<String> dependenciesOf(String moduleName) {
		return MODULES.getModuleByName(moduleName)
			.orElseThrow(() -> new AssertionError("Missing module: " + moduleName))
			.getDirectDependencies(MODULES)
			.uniqueModules()
			.map(module -> module.getIdentifier().toString())
			.toList();
	}

}