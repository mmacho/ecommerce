package com.shopstack.cart.internal.application.changequantity;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ChangeCartItemQuantityCommand(@NotNull UUID userId, @NotNull UUID productId, @Min(0) int quantity,
		@NotNull Long expectedVersion) {
}
