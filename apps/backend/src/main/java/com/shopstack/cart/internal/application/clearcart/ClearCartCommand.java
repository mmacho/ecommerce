package com.shopstack.cart.internal.application.clearcart;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ClearCartCommand(@NotNull UUID userId) {
}
