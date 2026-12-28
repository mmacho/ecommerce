package com.shopstack.identity.internal.web.dto;

import com.shopstack.identity.internal.application.AuthResult;
import java.util.UUID;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {

	public static AuthResponse from(AuthResult result) {
		return new AuthResponse(result.accessToken(), "Bearer", result.expiresInSeconds(),
				new UserResponse(result.userId(), result.email(), result.displayName(), result.role()));
	}

	public record UserResponse(UUID id, String email, String displayName, String role) {
	}
}
