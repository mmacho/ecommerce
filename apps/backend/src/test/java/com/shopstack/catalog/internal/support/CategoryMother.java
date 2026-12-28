package com.shopstack.catalog.internal.support;

import com.shopstack.catalog.internal.domain.Category;

public final class CategoryMother {

	private CategoryMother() {
	}

	public static Category keyboards() {
		return new Category("keyboards", "Keyboards");
	}

	public static Category audio() {
		return new Category("audio", "Audio");
	}

}
