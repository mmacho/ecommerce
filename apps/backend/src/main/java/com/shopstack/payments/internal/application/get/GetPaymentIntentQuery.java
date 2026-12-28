package com.shopstack.payments.internal.application.get;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GetPaymentIntentQuery(@NotNull UUID paymentIntentId, @NotNull UUID userId, boolean admin) {
}
