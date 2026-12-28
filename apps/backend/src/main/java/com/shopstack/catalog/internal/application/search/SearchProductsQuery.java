package com.shopstack.catalog.internal.application.search;

import com.shopstack.catalog.internal.application.ProductFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;

public record SearchProductsQuery(@NotNull @Valid ProductFilter filter, @NotNull Pageable pageable) {
}
