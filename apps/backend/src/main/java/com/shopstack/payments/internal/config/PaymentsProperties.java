package com.shopstack.payments.internal.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.payments")
public record PaymentsProperties(@NotBlank String webhookSecret) {
}
