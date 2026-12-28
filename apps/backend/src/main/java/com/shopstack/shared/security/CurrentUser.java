package com.shopstack.shared.security;

import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Read-only view of the authenticated JWT principal.
 *
 * <p>
 * Modules never depend on the identity module just to know who is calling: they read the
 * claims of the already-validated token.
 */
public record CurrentUser(UUID id, String email, String role) {

	public static CurrentUser from(Jwt jwt) {
		String subject = (jwt == null) ? null : jwt.getSubject();
		if (subject == null || subject.isBlank()) {
			throw new ApiException.Unauthorized("Invalid authenticated principal.");
		}
		try {
			UUID id = UUID.fromString(subject);
			String email = jwt.getClaimAsString("email");
			String role = jwt.getClaimAsString("role");
			return new CurrentUser(id, email == null ? "" : email, role == null ? "" : role);
		}
		catch (IllegalArgumentException ex) {
			throw new ApiException.Unauthorized("Invalid authenticated principal.");
		}
	}

	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}
}
