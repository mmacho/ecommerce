package com.shopstack.identity.internal.service;

import com.shopstack.identity.internal.domain.UserAccount;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues short-lived HS256 access tokens. Refresh tokens are intentionally out of scope. */
@Service
public class JwtService {

  private final JwtEncoder encoder;
  private final Duration ttl;

  public JwtService(JwtEncoder encoder, @Value("${app.security.jwt-ttl:PT8H}") Duration ttl) {
    this.encoder = encoder;
    this.ttl = ttl;
  }

  public String issueAccessToken(UserAccount user) {
    Instant now = Instant.now();
    JwtClaimsSet claims =
        JwtClaimsSet.builder()
            .issuer("shopstack")
            .subject(user.getId().toString())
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
