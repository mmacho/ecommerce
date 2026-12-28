package com.shopstack.catalog.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.internal.support.ProductMother;
import com.shopstack.shared.config.PersistenceConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, PersistenceConfig.class })
@ActiveProfiles("test")
@DisplayName("Product Repository Data Jpa IT")
class ProductRepositoryDataJpaIT {

	@Autowired
	private ProductRepository products;

	@Autowired
	private CategoryRepository categories;

	@Test
	void findWithCategoryById_loadsCategory() {

		Category category = categories.save(new Category("keyboards-test", "Keyboards Test"));
		Product saved = products.save(ProductMother.withCategory("k1-test", category, 5));

		Product found = products.findWithCategoryById(saved.getId()).orElseThrow();

		assertThat(found.getCategory().getSlug()).isEqualTo("keyboards-test");
		assertThat(found.getName()).isEqualTo("K1");
	}

}
