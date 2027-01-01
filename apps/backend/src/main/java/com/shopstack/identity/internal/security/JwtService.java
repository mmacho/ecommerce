package com.shopstack.identity.internal.security;

import com.shopstack.identity.internal.config.SecurityProperties;
import com.shopstack.identity.internal.domain.UserAccount;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Issues short-lived HS256 access tokens. Refresh tokens are intentionally out of scope.
 */
@Service
public class JwtService {

	private final JwtEncoder encoder;

	private final Duration ttl;

	private final String issuer;

	private final String audience;

	public JwtService(JwtEncoder encoder, SecurityProperties properties) {
		this.encoder = encoder;
		this.ttl = properties.jwtTtl();
		this.issuer = properties.jwtIssuer();
		this.audience = properties.jwtAudience();
	}

	public String issueAccessToken(UserAccount user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer(this.issuer)
			.subject(user.getId().toString())
			.audience(List.of(this.audience))
			.issuedAt(now)
			.expiresAt(now.plus(ttl))
			.claim("email", user.getEmail())
			.claim("name", user.getDisplayName())
			.claim("role", user.getRole().name())
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long ttlSeconds() {
		return ttl.toSeconds();
	}

}
