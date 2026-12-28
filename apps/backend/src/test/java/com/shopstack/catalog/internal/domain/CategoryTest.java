package com.shopstack.catalog.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Category")
class CategoryTest {

	@Test
	@DisplayName("creates category with id slug and name")
	void constructor_initializes() {
		Category category = new Category("keyboards", "Keyboards");

		assertThat(category.getId()).isNotNull();
		assertThat(category.getSlug()).isEqualTo("keyboards");
		assertThat(category.getName()).isEqualTo("Keyboards");
	}

}
