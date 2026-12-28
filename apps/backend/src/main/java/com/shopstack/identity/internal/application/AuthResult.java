package com.shopstack.identity.internal.application;

import java.util.UUID;

public record AuthResult(String accessToken, long expiresInSeconds, UUID userId, String email, String displayName,
		String role) {
}
