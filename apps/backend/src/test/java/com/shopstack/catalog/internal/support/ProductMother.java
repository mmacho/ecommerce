package com.shopstack.catalog.internal.support;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import java.math.BigDecimal;

public final class ProductMother {

	private ProductMother() {
	}

	public static Product keyboard(int stock) {
		return new Product("Mechanical Keyboard", "mechanical-keyboard", "Tactile switches", new BigDecimal("10.00"),
				stock, CategoryMother.keyboards());
	}

	public static Product withCategory(String slug, Category category, int stock) {
		return new Product("K1", slug, "desc", new BigDecimal("10.00"), stock, category);
	}

}
