package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.mock.web.MockHttpServletRequest;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.Date;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.UserAccount;
import static org.mockito.Mockito.when;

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
		SecretKey key = config.jwtSecretKey(new SecurityProperties("12345678901234567890123456789012",
				Duration.ofHours(8), "shopstack-api", "shopstack"));

		assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
		assertThat(key.getEncoded()).hasSize(32);
	}

	@Test
	@DisplayName("rejects blank jwt secret")
	void jwtSecretKey_blank_throws() {
		assertThatThrownBy(() -> config
			.jwtSecretKey(new SecurityProperties(" ", Duration.ofHours(8), "shopstack-api", "shopstack")))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	@DisplayName("rejects short jwt secret")
	void jwtSecretKey_short_throws() {
		assertThatThrownBy(() -> config
			.jwtSecretKey(new SecurityProperties("short", Duration.ofHours(8), "shopstack-api", "shopstack")))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	@DisplayName("builds jwt encoder and decoder")
	void jwtEncoderDecoder_roundTrip() {
		SecretKey key = config.jwtSecretKey(new SecurityProperties("12345678901234567890123456789012",
				Duration.ofHours(8), "shopstack-api", "shopstack"));
		JwtEncoder encoder = config.jwtEncoder(key);
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("shopstack")
			.audience(List.of("shopstack-api"))
			.subject("u1")
			.issuedAt(now)
			.expiresAt(now.plusSeconds(60))
			.claim("role", "USER")
			.build();
		Jwt jwt = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));

		Jwt decoded = config
			.jwtDecoder(key,
					new SecurityProperties("12345678901234567890123456789012", Duration.ofHours(8), "shopstack-api",
							"shopstack"),
					new M2mProperties(false, null, null), mock(ExternalUserSyncService.class))
			.decode(jwt.getTokenValue());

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
	@DisplayName("maps scope claims to SCOPE authorities for M2M tokens")
	void jwtAuthenticationConverter_mapsScopes() {
		JwtAuthenticationConverter converter = config.jwtAuthenticationConverter();
		Jwt m2m = Jwt.withTokenValue("t")
			.header("alg", "RS256")
			.subject("client-123")
			.claim("scope", "shopstack.read shopstack.write")
			.build();

		assertThat(converter.convert(m2m).getAuthorities()).extracting("authority")
			.contains("SCOPE_shopstack.read", "SCOPE_shopstack.write");
	}

	@Test
	@DisplayName("rejects M2M config when enabled without issuer/audience")
	@SuppressWarnings("NullAway") // intentional nulls validate constructor guard
	void m2mProperties_enabled_requiresIssuerAndAudience() {
		assertThatThrownBy(() -> new M2mProperties(true, " ", "api")).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new M2mProperties(true, "https://issuer.example", ""))
			.isInstanceOf(IllegalArgumentException.class);
		assertThat(new M2mProperties(false, null, null).enabled()).isFalse();
	}

	@Test
	@SuppressWarnings("NullAway") // disabled M2M config intentionally passes null
									// issuer/audience
	@DisplayName("when M2M is disabled, external tokens signed with another key are rejected")
	void jwtDecoder_m2mDisabled_rejectsExternalToken() {
		SecretKey key = config.jwtSecretKey(new SecurityProperties("12345678901234567890123456789012",
				Duration.ofHours(8), "shopstack-api", "shopstack"));
		SecretKey otherKey = config.jwtSecretKey(new SecurityProperties("abcdefghijklmnopqrstuvwxyz123456",
				Duration.ofHours(8), "shopstack-api", "shopstack"));
		JwtEncoder otherEncoder = config.jwtEncoder(otherKey);
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.issuer("https://external.example")
			.subject("client-1")
			.issuedAt(now)
			.expiresAt(now.plusSeconds(60))
			.claim("scope", "shopstack.read")
			.build();
		Jwt external = otherEncoder
			.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));

		assertThatThrownBy(() -> config
			.jwtDecoder(key,
					new SecurityProperties("12345678901234567890123456789012", Duration.ofHours(8), "shopstack-api",
							"shopstack"),
					new M2mProperties(false, null, null), mock(ExternalUserSyncService.class))
			.decode(external.getTokenValue())).isInstanceOf(Exception.class);
	}

	@Test
	@DisplayName("audience validator accepts matching audience and rejects missing")
	void audienceValidator_checksAudience() {
		SecurityConfig.AudienceValidator validator = new SecurityConfig.AudienceValidator("api.shopstack");
		Jwt withAudience = Jwt.withTokenValue("t")
			.header("alg", "RS256")
			.subject("c1")
			.audience(List.of("api.shopstack"))
			.build();
		Jwt withoutAudience = Jwt.withTokenValue("t")
			.header("alg", "RS256")
			.subject("c1")
			.audience(List.of("other"))
			.build();

		assertThat(validator.validate(withAudience).hasErrors()).isFalse();
		assertThat(validator.validate(withoutAudience).hasErrors()).isTrue();
	}

	@Test
	@DisplayName("builds cors configuration and rejects wildcard origin")
	void corsConfigurationSource_buildsAndValidates() {
		CorsConfigurationSource source = config
			.corsConfigurationSource(new CorsProperties("http://localhost:4200, https://shop.dev/"));
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setRequestURI("/api/products");
		CorsConfiguration cors = source.getCorsConfiguration(request);

		assertThat(cors).isNotNull();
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

	@Test
	@DisplayName("jwt converter maps roles array and scopes")
	void jwtConverter_mapsRolesArray() {
		SecurityConfig config = new SecurityConfig();
		Jwt jwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("sub")
			.claim("roles", List.of("ADMIN", "USER"))
			.claim("scope", "shopstack.read")
			.build();

		Authentication auth = config.jwtAuthenticationConverter().convert(jwt);
		assertThat(auth.getAuthorities()).extracting("authority")
			.contains("ROLE_ADMIN", "ROLE_USER", "SCOPE_shopstack.read");
	}

	@Test
	@DisplayName("extractRoles supports role and roles claims")
	void extractRoles_supportsVariants() {
		Jwt withRoles = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("s")
			.claim("roles", List.of("ADMIN"))
			.build();
		Jwt withRole = Jwt.withTokenValue("t").header("alg", "none").subject("s").claim("role", "USER").build();
		Jwt none = Jwt.withTokenValue("t").header("alg", "none").subject("s").build();
		assertThat(SecurityConfig.extractRoles(withRoles)).containsExactly("ADMIN");
		assertThat(SecurityConfig.extractRoles(withRole)).containsExactly("USER");
		assertThat(SecurityConfig.extractRoles(none)).isEmpty();
	}

	@Test
	@DisplayName("isUuid detects UUID subjects")
	void isUuid_detects() {
		assertThat(SecurityConfig.isUuid(UUID.randomUUID().toString())).isTrue();
		assertThat(SecurityConfig.isUuid("not-a-uuid")).isFalse();
	}

	@Test
	@DisplayName("resolveExternalUser keeps uuid/m2m and syncs external user")
	void resolveExternalUser_syncsExternal() {
		ExternalUserSyncService sync = mock(ExternalUserSyncService.class);
		UserAccount account = UserAccount.external("https://issuer", "sub-1", "u@example.com", "User", UserRole.USER);
		when(sync.sync("https://issuer", "sub-1", "u@example.com", "User", List.of("USER"), false)).thenReturn(account);

		Jwt uuidJwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject(UUID.randomUUID().toString())
			.claim("role", "USER")
			.build();
		assertThat(SecurityConfig.resolveExternalUser(uuidJwt, sync)).isSameAs(uuidJwt);

		Jwt m2mJwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("client-id")
			.claim("client_id", "client-id")
			.issuer("https://issuer")
			.build();
		assertThat(SecurityConfig.resolveExternalUser(m2mJwt, sync)).isSameAs(m2mJwt);

		Jwt external = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("sub-1")
			.issuer("https://issuer")
			.claim("email", "u@example.com")
			.claim("name", "User")
			.claim("roles", List.of("USER"))
			.build();
		Jwt resolved = SecurityConfig.resolveExternalUser(external, sync);
		assertThat(resolved.getSubject()).isEqualTo(account.getId().toString());
		assertThat(resolved.getClaimAsString("role")).isEqualTo("USER");
		assertThat(resolved.getClaimAsString("external_subject")).isEqualTo("sub-1");
	}

	@Test
	@DisplayName("buildM2mDecoder builds a decoder for issuer")
	void buildM2mDecoder_builds() throws Exception {
		HttpServer server = jwksServer();
		try {
			String issuer = "http://localhost:" + server.getAddress().getPort();
			M2mProperties props = new M2mProperties(true, issuer, "https://api.shopstack.local");

			JwtDecoder decoder = SecurityConfig.buildM2mDecoder(props);

			assertThat(decoder).isNotNull();
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	@DisplayName("buildM2mValidator accepts at+jwt access tokens and rejects unexpected typ")
	void buildM2mValidator_acceptsAtJwt() {
		M2mProperties props = new M2mProperties(true, "https://issuer.example/oidc", "https://api.shopstack.local");
		OAuth2TokenValidator<Jwt> validator = SecurityConfig.buildM2mValidator(props);

		Jwt atJwt = Jwt.withTokenValue("t")
			.header("alg", "ES384")
			.header("typ", "at+jwt")
			.subject("sub-1")
			.issuer("https://issuer.example/oidc")
			.audience(List.of("https://api.shopstack.local"))
			.issuedAt(Instant.now().minusSeconds(10))
			.expiresAt(Instant.now().plusSeconds(300))
			.build();
		Jwt plainJwt = Jwt.withTokenValue("t")
			.header("alg", "RS256")
			.header("typ", "JWT")
			.subject("sub-1")
			.issuer("https://issuer.example/oidc")
			.audience(List.of("https://api.shopstack.local"))
			.issuedAt(Instant.now().minusSeconds(10))
			.expiresAt(Instant.now().plusSeconds(300))
			.build();
		Jwt badTyp = Jwt.withTokenValue("t")
			.header("alg", "RS256")
			.header("typ", "id+token")
			.subject("sub-1")
			.issuer("https://issuer.example/oidc")
			.audience(List.of("https://api.shopstack.local"))
			.issuedAt(Instant.now().minusSeconds(10))
			.expiresAt(Instant.now().plusSeconds(300))
			.build();

		assertThat(validator.validate(atJwt).hasErrors()).isFalse();
		assertThat(validator.validate(plainJwt).hasErrors()).isFalse();
		assertThat(validator.validate(badTyp).hasErrors()).isTrue();
	}

	@Test
	@DisplayName("resolveExternalUser falls back to username when name missing")
	void resolveExternalUser_usernameFallback() throws Exception {
		ExternalUserSyncService sync = mock(ExternalUserSyncService.class);
		UserAccount linked = UserAccount.external("https://issuer.example/oidc", "ext-sub2", "u2@x.com", "User2",
				UserRole.USER);
		when(sync.sync(any(), any(), any(), any(), any(), anyBoolean())).thenReturn(linked);

		Jwt jwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("ext-sub2")
			.issuer("https://issuer.example/oidc")
			.claim("email", "u2@x.com")
			.claim("username", "User2")
			.build();

		Jwt resolved = SecurityConfig.resolveExternalUser(jwt, sync);
		assertThat(resolved.getClaimAsString("external_subject")).isEqualTo("ext-sub2");
	}

	@Test
	@DisplayName("AudienceValidator accepts matching audience and rejects missing")
	void audienceValidator_works() {
		SecurityConfig.AudienceValidator validator = new SecurityConfig.AudienceValidator(
				"https://api.shopstack.local");
		Jwt ok = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("s")
			.audience(List.of("https://api.shopstack.local"))
			.build();
		Jwt bad = Jwt.withTokenValue("t").header("alg", "none").subject("s").audience(List.of("other")).build();
		Jwt none = Jwt.withTokenValue("t").header("alg", "none").subject("s").claim("x", "y").build();

		assertThat(validator.validate(ok).hasErrors()).isFalse();
		assertThat(validator.validate(bad).hasErrors()).isTrue();
		assertThat(validator.validate(none).hasErrors()).isTrue();
	}

	@Test
	@DisplayName("jwtDecoder M2M path decodes external token and resolves user")
	void jwtDecoder_m2mEnabled_decodesExternalToken() throws Exception {
		// JWKS server
		RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("test-kid").generate();
		String jwks = "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}";
		HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/jwks", exchange -> {
			byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		try {
			String issuer = "http://localhost:" + server.getAddress().getPort();
			String discovery = "{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + issuer + "/jwks\"}";
			server.createContext("/.well-known/openid-configuration", exchange -> {
				byte[] body = discovery.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			SecretKey key = new SecretKeySpec("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8),
					"HmacSHA256");
			M2mProperties m2m = new M2mProperties(true, issuer, "https://api.shopstack.local");
			ExternalUserSyncService sync = mock(ExternalUserSyncService.class);
			UserAccount linked = UserAccount.external(issuer, "ext-sub", "u@x.com", "User", UserRole.USER);
			when(sync.sync(any(), any(), any(), any(), any(), anyBoolean())).thenReturn(linked);

			SecurityConfig config = new SecurityConfig();
			JwtDecoder decoder = config.jwtDecoder(key, new SecurityProperties("12345678901234567890123456789012",
					Duration.ofHours(8), "shopstack-api", "shopstack"), m2m, sync);

			JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(issuer)
				.subject("ext-sub")
				.audience("https://api.shopstack.local")
				.issueTime(Date.from(Instant.now().minusSeconds(10)))
				.expirationTime(Date.from(Instant.now().plusSeconds(300)))
				.claim("email", "u@x.com")
				.claim("name", "User")
				.claim("email_verified", true)
				.build();
			JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-kid")
				.type(JOSEObjectType.JWT)
				.build();
			SignedJWT signed = new SignedJWT(header, claims);
			signed.sign(new RSASSASigner(rsaKey));
			String token = signed.serialize();

			Jwt jwt = decoder.decode(token);

			assertThat(jwt.getSubject()).isEqualTo(linked.getId().toString());
			assertThat(jwt.getClaimAsString("external_subject")).isEqualTo("ext-sub");
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	@DisplayName("jwtDecoder M2M enabled still accepts internal ShopStack token")
	void jwtDecoder_m2mEnabled_acceptsInternalToken() throws Exception {
		HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
		RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("test-kid").generate();
		String jwks = "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}";
		server.createContext("/jwks", exchange -> {
			byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		try {
			String issuer = "http://localhost:" + server.getAddress().getPort();
			String discovery = "{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + issuer + "/jwks\"}";
			server.createContext("/.well-known/openid-configuration", exchange -> {
				byte[] body = discovery.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			SecretKey key = new SecretKeySpec("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8),
					"HmacSHA256");
			M2mProperties m2m = new M2mProperties(true, issuer, "https://api.shopstack.local");
			ExternalUserSyncService sync = mock(ExternalUserSyncService.class);
			SecurityConfig config = new SecurityConfig();
			JwtDecoder decoder = config.jwtDecoder(key, new SecurityProperties("12345678901234567890123456789012",
					Duration.ofHours(8), "shopstack-api", "shopstack"), m2m, sync);

			JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
			JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("shopstack")
				.audience(List.of("shopstack-api"))
				.subject("11111111-1111-1111-1111-111111111111")
				.issuedAt(Instant.now().minusSeconds(10))
				.expiresAt(Instant.now().plusSeconds(300))
				.claim("role", "USER")
				.build();
			String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
				.getTokenValue();

			Jwt jwt = decoder.decode(token);
			assertThat(jwt.getSubject()).isEqualTo("11111111-1111-1111-1111-111111111111");
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	@DisplayName("isMachineClientToken detects machine vs user tokens")
	void isMachineClientToken_cases() {
		Jwt m2mSameSub = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("client-1")
			.claim("client_id", "client-1")
			.build();
		assertThat(SecurityConfig.isMachineClientToken(m2mSameSub, "client-1")).isTrue();

		Jwt m2mClientCredentials = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("sub")
			.claim("client_id", "client-1")
			.claim("grant_type", "client_credentials")
			.build();
		assertThat(SecurityConfig.isMachineClientToken(m2mClientCredentials, "sub")).isTrue();

		Jwt m2mNoProfile = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("m2m-client")
			.claim("client_id", "client-1")
			.claim("scope", "shopstack.read")
			.build();
		assertThat(SecurityConfig.isMachineClientToken(m2mNoProfile, "m2m-client")).isTrue();

		Jwt userToken = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("user-1")
			.claim("client_id", "spa-app")
			.claim("roles", List.of("ADMIN"))
			.build();
		assertThat(SecurityConfig.isMachineClientToken(userToken, "user-1")).isFalse();

		Jwt noClientNoProfile = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("m2m-client")
			.claim("scope", "x")
			.build();
		assertThat(SecurityConfig.isMachineClientToken(noClientNoProfile, "m2m-client")).isTrue();

		Jwt noClientWithEmail = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("user-1")
			.claim("email", "a@b.com")
			.build();
		assertThat(SecurityConfig.isMachineClientToken(noClientWithEmail, "user-1")).isFalse();
	}

	private static HttpServer jwksServer() throws Exception {
		RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("test-kid").generate();
		String jwks = "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}";
		HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
		server.createContext("/jwks", exchange -> {
			byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		server.start();
		String issuer = "http://localhost:" + server.getAddress().getPort();
		String discovery = "{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + issuer + "/jwks\"}";
		server.createContext("/.well-known/openid-configuration", exchange -> {
			byte[] body = discovery.getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		return server;
	}

}
