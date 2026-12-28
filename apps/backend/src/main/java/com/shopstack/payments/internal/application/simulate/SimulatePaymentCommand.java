package com.shopstack.payments.internal.application.simulate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SimulatePaymentCommand(@NotNull UUID paymentIntentId, @NotNull Long expectedVersion, @NotNull UUID userId,
		boolean admin, @NotBlank String cardNumber, @NotBlank String scenario) {
}
