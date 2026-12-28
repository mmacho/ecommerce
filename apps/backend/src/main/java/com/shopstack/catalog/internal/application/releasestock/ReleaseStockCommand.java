package com.shopstack.catalog.internal.application.releasestock;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ReleaseStockCommand(@NotNull UUID productId, @Min(1) int quantity) {
}
