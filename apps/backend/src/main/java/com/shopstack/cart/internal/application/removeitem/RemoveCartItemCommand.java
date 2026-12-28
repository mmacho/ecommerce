package com.shopstack.cart.internal.application.removeitem;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record RemoveCartItemCommand(@NotNull UUID userId, @NotNull UUID productId, @NotNull Long expectedVersion) {
}
