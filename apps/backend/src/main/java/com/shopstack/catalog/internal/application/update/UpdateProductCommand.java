package com.shopstack.catalog.internal.application.update;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record UpdateProductCommand(@NotNull UUID productId, @NotNull Long expectedVersion,
		@NotBlank @Size(max = 160) String name, @Size(max = 2000) String description,
		@NotNull @DecimalMin("0.01") BigDecimal price, @Min(0) int stock, @NotBlank String categorySlug) {
}
