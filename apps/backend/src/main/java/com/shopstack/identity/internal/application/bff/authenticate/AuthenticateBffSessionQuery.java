package com.shopstack.identity.internal.application.bff.authenticate;

import jakarta.validation.constraints.NotBlank;

public record AuthenticateBffSessionQuery(@NotBlank String sessionId) {
}
