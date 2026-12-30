package com.shopstack.identity.internal.application.bff.completecallback;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CompleteBffCallbackCommand(@NotBlank String code, @NotBlank String expectedNonce,
		@NotBlank String codeVerifier, @Size(max = 64) String ipAddress, @Size(max = 512) String userAgent) {
}
