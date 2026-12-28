package com.shopstack.catalog.internal.application;

import java.math.BigDecimal;
import org.jspecify.annotations.Nullable;

/** Immutable filter input for the catalog search use case. */
public record ProductFilter(@Nullable String q, @Nullable String category, @Nullable BigDecimal minPrice,
		@Nullable BigDecimal maxPrice, @Nullable Boolean inStock) {
}
