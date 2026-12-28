package com.shopstack.orders.internal.application.orderpayment;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MarkOrderPaidCommand(@NotNull UUID paymentIntentId, @NotNull UUID orderId, @NotNull UUID userId,
		@NotBlank @Email String customerEmail, @NotNull @Positive BigDecimal amount, @NotNull Instant occurredAt) {
}
