package com.shopstack.payments.internal.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Payload of the simulated provider callback. */
public record WebhookRequest(
    @NotNull UUID paymentIntentId, @NotBlank String status, String reason) {}
