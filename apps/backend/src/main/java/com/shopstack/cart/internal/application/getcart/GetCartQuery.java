package com.shopstack.cart.internal.application.getcart;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GetCartQuery(@NotNull UUID userId) {
}
