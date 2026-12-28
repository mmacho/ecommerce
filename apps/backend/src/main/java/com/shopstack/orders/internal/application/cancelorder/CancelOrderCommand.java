package com.shopstack.orders.internal.application.cancelorder;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CancelOrderCommand(@NotNull UUID orderId, @NotNull Long expectedVersion, @NotNull UUID requesterId,
		boolean admin) {
}
