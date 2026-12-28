package com.shopstack.orders.internal.application.listorders;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public record ListOrdersQuery(@NotNull UUID userId, @NotNull Pageable pageable) {
}
