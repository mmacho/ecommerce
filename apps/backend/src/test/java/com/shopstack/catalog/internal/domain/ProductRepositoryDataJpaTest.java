package com.shopstack.catalog.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ProductRepositoryDataJpaTest {

	@Autowired
	private ProductRepository products;

	@Autowired
	private CategoryRepository categories;

	@Test
	void findWithCategoryById_loadsCategory() {
		Category category = categories.save(new Category("keyboards-test", "Keyboards Test"));
		Product saved = products
			.save(new Product("K1", "k1-test", "desc", new java.math.BigDecimal("10.00"), 5, category));

		Product found = products.findWithCategoryById(saved.getId()).orElseThrow();

		assertThat(found.getCategory().getSlug()).isEqualTo("keyboards-test");
		assertThat(found.getName()).isEqualTo("K1");
	}

}