package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.mock.web.MockHttpServletRequest;

@DisplayName("Security config")
class SecurityConfigTest {

	private final SecurityConfig config = new SecurityConfig();

	@Test
	@DisplayName("exposes role hierarchy from domain roles")
	void roleHierarchy_usesDomainHierarchy() {
		RoleHierarchy hierarchy = SecurityConfig.roleHierarchy();

		assertThat(hierarchy.getReachableGrantedAuthorities(List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))))
			.extracting("authority")
			.contains("ROLE_ADMIN", "ROLE_USER");
	}

	@Test
	@DisplayName("creates password encoder")
	void passwordEncoder_encodesPassword() {
		PasswordEncoder encoder = config.passwordEncoder();

		assertThat(encoder.matches("secret", encoder.encode("secret"))).isTrue();
	}

	@Test
	@DisplayName("builds jwt secret key for valid secret")
	void jwtSecretKey_valid_buildsKey() {
		SecretKey key = config
			.jwtSecretKey(new SecurityProperties("12345678901234567890123456789012", Duration.ofHours(8)));

		assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
		assertThat(key.getEncoded()).hasSize(32);
	}

	@Test
	@DisplayName("rejects blank jwt secret")
	void jwtSecretKey_blank_throws() {
		assertThatThrownBy(() -> config.jwtSecretKey(new SecurityProperties(" ", Duration.ofHours(8))))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	@DisplayName("rejects short jwt secret")
	void jwtSecretKey_short_throws() {
		assertThatThrownBy(() -> config.jwtSecretKey(new SecurityProperties("short", Duration.ofHours(8))))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	@DisplayName("builds jwt encoder and decoder")
	void jwtEncoderDecoder_roundTrip() {
		SecretKey key = config
			.jwtSecretKey(new SecurityProperties("12345678901234567890123456789012", Duration.ofHours(8)));
		JwtEncoder encoder = config.jwtEncoder(key);
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("shopstack")
			.subject("u1")
			.issuedAt(now)
			.expiresAt(now.plusSeconds(60))
			.claim("role", "USER")
			.build();
		Jwt jwt = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));

		Jwt decoded = config.jwtDecoder(key).decode(jwt.getTokenValue());

		assertThat(decoded.getSubject()).isEqualTo("u1");
	}

	@Test
	@DisplayName("maps role claim to authority and ignores missing role")
	void jwtAuthenticationConverter_mapsRole() {
		JwtAuthenticationConverter converter = config.jwtAuthenticationConverter();
		Jwt withRole = Jwt.withTokenValue("t").header("alg", "HS256").claim("role", "ADMIN").subject("u1").build();
		Jwt withoutRole = Jwt.withTokenValue("t").header("alg", "HS256").subject("u1").build();

		assertThat(converter.convert(withRole).getAuthorities()).extracting("authority").contains("ROLE_ADMIN");
		assertThat(converter.convert(withoutRole).getAuthorities()).extracting("authority")
			.doesNotContain("ROLE_ADMIN")
			.doesNotContain("ROLE_USER");
	}

	@Test
	@DisplayName("builds cors configuration and rejects wildcard origin")
	void corsConfigurationSource_buildsAndValidates() {
		CorsConfigurationSource source = config
			.corsConfigurationSource(new CorsProperties("http://localhost:4200, https://shop.dev/"));
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRequestURI("/api/products");
		CorsConfiguration cors = source.getCorsConfiguration(request);

		assertThat(cors.getAllowedOrigins()).containsExactly("http://localhost:4200", "https://shop.dev");
		assertThat(cors.getAllowedMethods()).contains("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
		assertThat(cors.getAllowedHeaders()).contains("Authorization", "Content-Type", "Idempotency-Key", "If-Match",
				"X-Correlation-Id", "X-Webhook-Secret");
		assertThat(cors.getExposedHeaders()).contains("ETag", "Location", "X-Correlation-Id");
		assertThat(cors.getAllowCredentials()).isTrue();
		assertThat(cors.getMaxAge()).isEqualTo(3600L);

		assertThatThrownBy(() -> config.corsConfigurationSource(new CorsProperties("*")))
			.isInstanceOf(IllegalStateException.class);
	}

}
