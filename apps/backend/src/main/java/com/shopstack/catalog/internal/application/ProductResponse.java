package com.shopstack.catalog.internal.application;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(UUID id, String name, String slug, String description, BigDecimal price, int stock,
		String categorySlug, String categoryName, boolean active, long version) {
}
