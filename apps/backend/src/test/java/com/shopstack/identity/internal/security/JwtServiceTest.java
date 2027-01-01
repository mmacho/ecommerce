package com.shopstack.identity.internal.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.config.SecurityProperties;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.UserAccount;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

@DisplayName("JWT service")
class JwtServiceTest {

	@Test
	@DisplayName("issues access token with expected claims and ttl")
	void issueAccessToken_buildsClaims() {
		JwtEncoder encoder = mock(JwtEncoder.class);
		Jwt jwt = mock(Jwt.class);
		when(jwt.getTokenValue()).thenReturn("token-value");
		when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);
		SecurityProperties properties = new SecurityProperties("secret", Duration.ofMinutes(15), "shopstack-api",
				"shopstack");
		JwtService service = new JwtService(encoder, properties);
		UserAccount user = mock(UserAccount.class);
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(user.getId()).thenReturn(userId);
		when(user.getEmail()).thenReturn("user@shopstack.dev");
		when(user.getDisplayName()).thenReturn("User");
		when(user.getRole()).thenReturn(UserRole.USER);

		String token = service.issueAccessToken(user);

		assertThat(token).isEqualTo("token-value");
		ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
		verify(encoder).encode(captor.capture());
		JwtEncoderParameters params = captor.getValue();
		assertThat(Objects.requireNonNull(params.getJwsHeader()).getAlgorithm().getName()).isEqualTo("HS256");
		assertThat(params.getClaims().getSubject()).isEqualTo(userId.toString());
		assertThat(params.getClaims().<String>getClaim("iss")).isEqualTo("shopstack");
		assertThat(params.getClaims().<String>getClaim("email")).isEqualTo("user@shopstack.dev");
		assertThat(params.getClaims().<String>getClaim("name")).isEqualTo("User");
		assertThat(params.getClaims().<String>getClaim("role")).isEqualTo("USER");
		assertThat(params.getClaims().getExpiresAt()).isAfter(params.getClaims().getIssuedAt());
	}

	@Test
	@DisplayName("exposes ttl seconds")
	void ttlSeconds_returnsConfiguredValue() {
		JwtService service = new JwtService(mock(JwtEncoder.class),
				new SecurityProperties("secret", Duration.ofMinutes(15), "shopstack-api", "shopstack"));

		assertThat(service.ttlSeconds()).isEqualTo(900L);
	}

}
