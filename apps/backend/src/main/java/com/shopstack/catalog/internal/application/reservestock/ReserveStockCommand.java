package com.shopstack.catalog.internal.application.reservestock;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ReserveStockCommand(@NotNull UUID productId, @Min(1) int quantity) {
}
