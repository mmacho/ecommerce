package com.shopstack.cart.internal.application.additem;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AddCartItemCommand(@NotNull UUID userId, @NotNull UUID productId, @Min(1) int quantity) {
}
