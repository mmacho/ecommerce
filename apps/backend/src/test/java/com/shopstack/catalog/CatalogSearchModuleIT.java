package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.internal.application.ProductFilter;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.search.SearchProductsQuery;
import com.shopstack.catalog.internal.application.search.SearchProductsQueryHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
@DisplayName("Catalog Search Module IT")
class CatalogSearchModuleIT {

	@Autowired
	SearchProductsQueryHandler searchProducts;

	@Test
	void filtersByCategoryAndAvailability() {
		Page<ProductResponse> page = searchProducts
			.handle(new SearchProductsQuery(new ProductFilter(null, "audio", null, null, true), PageRequest.of(0, 20)));

		assertThat(page.getContent()).isNotEmpty();
		assertThat(page.getContent()).allSatisfy(product -> {
			assertThat(product.categorySlug()).isEqualTo("audio");
			assertThat(product.stock()).isPositive();
		});
	}

	@Test
	void combinesTextPriceAndStockFilters() {
		Page<ProductResponse> page = searchProducts.handle(
				new SearchProductsQuery(new ProductFilter("altavoz", null, null, null, true), PageRequest.of(0, 20)));

		assertThat(page.getContent()).extracting(ProductResponse::name).containsExactly("Altavoz Mini Beat");
	}

	@Test
	void paginatesDeterministically() {
		Page<ProductResponse> first = searchProducts.handle(new SearchProductsQuery(
				new ProductFilter(null, null, null, null, null), PageRequest.of(0, 5, Sort.by("name"))));
		Page<ProductResponse> second = searchProducts.handle(new SearchProductsQuery(
				new ProductFilter(null, null, null, null, null), PageRequest.of(1, 5, Sort.by("name"))));

		assertThat(first.getContent()).hasSize(5);
		assertThat(second.getContent()).hasSize(5);
		assertThat(first.getContent()).doesNotContainAnyElementsOf(second.getContent());
		assertThat(first.getTotalElements()).isGreaterThanOrEqualTo(12);
	}

}
