package com.shopstack.orders.internal.application.placeorder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record PlaceOrderCommand(@NotNull UUID userId, @NotBlank String customerEmail, @NotBlank String idempotencyKey,
		@NotEmpty List<@Valid Line> lines) {

	public PlaceOrderCommand {
		lines = List.copyOf(lines);
	}

	public record Line(@NotNull UUID productId, @Min(1) int quantity) {
	}
}
