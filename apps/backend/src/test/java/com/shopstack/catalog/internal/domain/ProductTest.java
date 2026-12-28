package com.shopstack.catalog.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Product")
class ProductTest {

	@Test
	@DisplayName("creates active product with generated id")
	void create_initializes() {
		Category category = mock(Category.class);

		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10, category);

		assertThat(product.getId()).isNotNull();
		assertThat(product.getName()).isEqualTo("Keyboard");
		assertThat(product.getSlug()).isEqualTo("keyboard");
		assertThat(product.getDescription()).isEqualTo("Mechanical");
		assertThat(product.getPrice()).isEqualByComparingTo("99.90");
		assertThat(product.getStock()).isEqualTo(10);
		assertThat(product.getCategory()).isSameAs(category);
		assertThat(product.isActive()).isTrue();
	}

	@Test
	@DisplayName("reserves stock when enough is available")
	void reserve_enoughStock_decrements() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10,
				mock(Category.class));

		product.reserve(3);

		assertThat(product.getStock()).isEqualTo(7);
	}

	@Test
	@DisplayName("rejects non-positive reserve quantity")
	void reserve_nonPositive_throwsBadRequest() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10,
				mock(Category.class));

		assertThatThrownBy(() -> product.reserve(0)).isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("rejects reserve when stock is insufficient")
	void reserve_insufficient_throwsConflict() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 2,
				mock(Category.class));

		assertThatThrownBy(() -> product.reserve(3)).isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("Keyboard");
	}

	@Test
	@DisplayName("releases stock")
	void release_positive_increments() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 2,
				mock(Category.class));

		product.release(3);

		assertThat(product.getStock()).isEqualTo(5);
	}

	@Test
	@DisplayName("rejects non-positive release quantity")
	void release_nonPositive_throwsBadRequest() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 2,
				mock(Category.class));

		assertThatThrownBy(() -> product.release(0)).isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("updates product details")
	void updateDetails_valid_updates() {
		Category category = mock(Category.class);
		Category newCategory = mock(Category.class);
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10, category);

		product.updateDetails("New", "Desc", new BigDecimal("10.00"), 5, newCategory);

		assertThat(product.getName()).isEqualTo("New");
		assertThat(product.getDescription()).isEqualTo("Desc");
		assertThat(product.getPrice()).isEqualByComparingTo("10.00");
		assertThat(product.getStock()).isEqualTo(5);
		assertThat(product.getCategory()).isSameAs(newCategory);
	}

	@Test
	@DisplayName("rejects negative stock on update")
	void updateDetails_negativeStock_throwsBadRequest() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10,
				mock(Category.class));

		assertThatThrownBy(
				() -> product.updateDetails("New", "Desc", new BigDecimal("10.00"), -1, mock(Category.class)))
			.isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("deactivates product")
	void deactivate_setsInactive() {
		Product product = Product.create("Keyboard", "keyboard", "Mechanical", new BigDecimal("99.90"), 10,
				mock(Category.class));

		product.deactivate();

		assertThat(product.isActive()).isFalse();
	}

}
