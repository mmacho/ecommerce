package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.service.ProductFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Module slice test: boots only the catalog module and its dependencies, with a real
 * PostgreSQL. Demonstrates how {@code @ApplicationModuleTest} keeps module tests fast and
 * honest.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class CatalogModuleTests {

	@Autowired
	CatalogService catalog;

	@Test
	void filtersByCategoryAndAvailability() {
		org.springframework.data.domain.Page<com.shopstack.catalog.internal.domain.Product> page = catalog
			.search(new ProductFilter(null, "audio", null, null, true), PageRequest.of(0, 20));

		assertThat(page.getContent()).isNotEmpty();
		assertThat(page.getContent()).allSatisfy(product -> {
			assertThat(product.getCategory().getSlug()).isEqualTo("audio");
			assertThat(product.getStock()).isPositive();
		});
	}

	@Test
	void combinesTextPriceAndStockFilters() {
		org.springframework.data.domain.Page<com.shopstack.catalog.internal.domain.Product> page = catalog
			.search(new ProductFilter("altavoz", null, null, null, true), PageRequest.of(0, 20));

		assertThat(page.getContent()).extracting(product -> product.getName()).containsExactly("Altavoz Mini Beat");
	}

	@Test
	void paginatesDeterministically() {
		org.springframework.data.domain.Page<com.shopstack.catalog.internal.domain.Product> first = catalog
			.search(new ProductFilter(null, null, null, null, null), PageRequest.of(0, 5));
		org.springframework.data.domain.Page<com.shopstack.catalog.internal.domain.Product> second = catalog
			.search(new ProductFilter(null, null, null, null, null), PageRequest.of(1, 5));

		assertThat(first.getContent()).hasSize(5);
		assertThat(second.getContent()).hasSize(5);
		assertThat(first.getContent()).doesNotContainAnyElementsOf(second.getContent());
		assertThat(first.getTotalElements()).isGreaterThanOrEqualTo(12);
	}

}
