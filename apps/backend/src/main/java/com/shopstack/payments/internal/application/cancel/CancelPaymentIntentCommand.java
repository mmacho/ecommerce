package com.shopstack.payments.internal.application.cancel;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CancelPaymentIntentCommand(@NotNull UUID paymentIntentId) {
}
