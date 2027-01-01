package com.shopstack.identity.internal.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(@NotBlank String jwtSecret, @DefaultValue("PT8H") @NotNull Duration jwtTtl,
		@DefaultValue("shopstack-api") @NotBlank String jwtAudience,
		@DefaultValue("shopstack") @NotBlank String jwtIssuer) {
}
