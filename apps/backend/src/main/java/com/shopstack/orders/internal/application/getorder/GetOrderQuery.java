package com.shopstack.orders.internal.application.getorder;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GetOrderQuery(@NotNull UUID orderId, @NotNull UUID requesterId, boolean admin) {
}
