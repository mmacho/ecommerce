package com.shopstack.shared.security;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Read-only view of the authenticated JWT principal.
 *
 * <p>Modules never depend on the identity module just to know who is calling: they read the claims
 * of the already-validated token.
 */
public record CurrentUser(UUID id, String email, String role) {

  public static CurrentUser from(Jwt jwt) {
    return new CurrentUser(
        UUID.fromString(jwt.getSubject()),
        jwt.getClaimAsString("email"),
        jwt.getClaimAsString("role"));
  }

  public boolean isAdmin() {
    return "ADMIN".equals(role);
  }
}
