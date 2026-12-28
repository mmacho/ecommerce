package com.shopstack.catalog.internal.application.find;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FindProductQuery(@NotNull UUID productId) {
}
