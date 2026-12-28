package com.shopstack.payments.internal.application.webhook;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record HandleWebhookCommand(@NotBlank String secret, @NotNull UUID paymentIntentId, @NotBlank String status,
		@Nullable String reason) {
}
