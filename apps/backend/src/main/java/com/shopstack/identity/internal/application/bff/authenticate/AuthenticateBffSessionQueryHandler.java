package com.shopstack.identity.internal.application.bff.authenticate;

import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class AuthenticateBffSessionQueryHandler {

	private final WebSessionRepository sessions;

	private final UserRepository users;

	@Transactional
	public Optional<JwtAuthenticationToken> handle(@Valid AuthenticateBffSessionQuery query) {
		try {
			UUID id = UUID.fromString(query.sessionId());
			Instant now = Instant.now();
			return sessions.findByIdAndRevokedAtIsNullAndExpiresAtAfter(id, now)
				.flatMap(session -> users.findById(session.getUserId()).map(user -> {
					session.touch(now);
					String role = "ROLE_" + user.getRole().name();
					Jwt jwt = new Jwt("session-" + session.getId(), session.getCreatedAt(), session.getExpiresAt(),
							Map.of("alg", "none"),
							Map.of("sub", user.getId().toString(), "email", user.getEmail(), "name",
									user.getDisplayName(), "role", user.getRole().name(), "sid",
									session.getId().toString()));
					return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)),
							user.getId().toString());
				}));
		}
		catch (IllegalArgumentException ex) {
			return Optional.empty();
		}
	}

}
