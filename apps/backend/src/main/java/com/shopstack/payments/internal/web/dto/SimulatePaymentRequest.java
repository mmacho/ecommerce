package com.shopstack.payments.internal.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SimulatePaymentRequest(
    @NotBlank @Pattern(regexp = "[0-9 ]{13,23}", message = "must contain 13-19 digits")
        String cardNumber,
    @Pattern(
            regexp = "APPROVED|DECLINED|TIMEOUT",
            message = "must be APPROVED, DECLINED or TIMEOUT")
        String scenario) {}
