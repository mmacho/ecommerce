package com.shopstack.shared.security;

import com.shopstack.shared.error.ApiException;
import java.util.Optional;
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
		String subject = requireSubject(jwt);
		Optional<UUID> id = parseUuid(subject);
		String email = claimOrDefault(jwt, "email", id.isEmpty() ? subject : "");
		String role = claimOrDefault(jwt, "role", id.isEmpty() ? "M2M" : "");
		return new CurrentUser(id.orElse(SystemActors.SYSTEM_USER_ID), email, role);
	}

	public boolean isAdmin() {
		return "ADMIN".equals(role);
	}

	private static String requireSubject(Jwt jwt) {
		String subject = (jwt == null) ? null : jwt.getSubject();
		if (subject == null || subject.isBlank()) {
			throw new ApiException.Unauthorized("Invalid authenticated principal.");
		}
		return subject;
	}

	private static Optional<UUID> parseUuid(String subject) {
		try {
			return Optional.of(UUID.fromString(subject));
		}
		catch (IllegalArgumentException ex) {
			// M2M/client-credentials tokens may use a non-UUID subject.
			return Optional.empty();
		}
	}

	private static String claimOrDefault(Jwt jwt, String claim, String defaultValue) {
		String value = jwt.getClaimAsString(claim);
		return value == null ? defaultValue : value;
	}

}
