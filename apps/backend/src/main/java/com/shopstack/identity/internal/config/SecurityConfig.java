package com.shopstack.identity.internal.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRole;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import jakarta.servlet.http.HttpServletResponse;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Slf4j
@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties({ AdminBootstrapProperties.class, SecurityProperties.class, CorsProperties.class,
		M2mProperties.class })
public class SecurityConfig {

	@Bean
	static RoleHierarchy roleHierarchy() {
		return RoleHierarchyImpl.fromHierarchy(UserRole.roleHierarchy());
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	SecretKey jwtSecretKey(SecurityProperties securityProperties) {
		String secret = securityProperties.jwtSecret();
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("app.security.jwt-secret must be configured.");
		}
		byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException("app.security.jwt-secret must be at least 32 bytes (256 bits) for HS256.");
		}
		return new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey secretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey secretKey, M2mProperties m2mProperties,
			ExternalUserSyncService externalUserSyncService) {
		NimbusJwtDecoder shopstackDecoder = NimbusJwtDecoder.withSecretKey(secretKey)
			.macAlgorithm(MacAlgorithm.HS256)
			.build();
		if (!m2mProperties.enabled()) {
			return shopstackDecoder;
		}
		NimbusJwtDecoder m2mDecoder = buildM2mDecoder(m2mProperties);
		OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(m2mProperties.issuer());
		OAuth2TokenValidator<Jwt> audienceValidator = new AudienceValidator(m2mProperties.audience());
		m2mDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, audienceValidator));
		return token -> {
			try {
				return shopstackDecoder.decode(token);
			}
			catch (JwtException ex) {
				Jwt decoded = m2mDecoder.decode(token);
				return resolveExternalUser(decoded, externalUserSyncService);
			}
		};
	}

	static Jwt resolveExternalUser(Jwt jwt, ExternalUserSyncService externalUserSyncService) {
		String subject = jwt.getSubject();
		if (subject == null || subject.isBlank() || isUuid(subject) || isMachineClientToken(jwt, subject)) {
			return jwt;
		}
		URL issuerUrl = jwt.getIssuer();
		String issuer = issuerUrl == null ? "" : issuerUrl.toString();
		String email = jwt.getClaimAsString("email");
		String name = jwt.getClaimAsString("name");
		if (name == null || name.isBlank()) {
			name = jwt.getClaimAsString("username");
		}
		Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");
		List<String> roles = extractRoles(jwt);
		UserAccount user = externalUserSyncService.sync(issuer, subject, email, name, roles,
				Boolean.TRUE.equals(emailVerified));
		Map<String, Object> claims = new HashMap<>(jwt.getClaims());
		claims.put("sub", user.getId().toString());
		claims.put("email", user.getEmail());
		claims.put("name", user.getDisplayName());
		claims.put("role", user.getRole().name());
		claims.put("external_subject", subject);
		return new Jwt(jwt.getTokenValue(), jwt.getIssuedAt(), jwt.getExpiresAt(), jwt.getHeaders(), claims);
	}

	static List<String> extractRoles(Jwt jwt) {
		Object rolesObj = jwt.getClaims().get("roles");
		if (rolesObj instanceof Collection<?> roles) {
			List<String> result = new ArrayList<>();
			for (Object role : roles) {
				if (role != null && !role.toString().isBlank()) {
					result.add(role.toString());
				}
			}
			return result;
		}
		String role = jwt.getClaimAsString("role");
		return (role == null || role.isBlank()) ? List.of() : List.of(role);
	}

	static boolean isUuid(String value) {
		try {
			UUID.fromString(value);
			return true;
		}
		catch (IllegalArgumentException ex) {
			return false;
		}
	}

	static boolean isMachineClientToken(Jwt jwt, String subject) {
		String clientId = jwt.getClaimAsString("client_id");
		if (clientId == null || clientId.isBlank()) {
			return false;
		}
		return subject.equals(clientId) || "client_credentials".equals(jwt.getClaimAsString("grant_type"));
	}

	static NimbusJwtDecoder buildM2mDecoder(M2mProperties m2mProperties) {
		// Accept Logto access tokens (typ=at+jwt). Signature/iss/aud/exp are still
		// validated.
		return NimbusJwtDecoder.withIssuerLocation(m2mProperties.issuer()).validateType(false).build();
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter scopes = new JwtGrantedAuthoritiesConverter();
		scopes.setAuthorityPrefix("SCOPE_");

		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			Collection<GrantedAuthority> authorities = new ArrayList<>();
			for (String role : extractRoles(jwt)) {
				authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT)));
			}
			Collection<GrantedAuthority> scopeAuthorities = scopes.convert(jwt);
			if (scopeAuthorities != null) {
				authorities.addAll(scopeAuthorities);
			}
			return authorities;
		});
		return converter;
	}

	@Bean
	SecurityFilterChain apiSecurity(HttpSecurity http, CorsConfigurationSource corsConfigurationSource,
			JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
		http.csrf(AbstractHttpConfigurer::disable)
			.cors(cors -> cors.configurationSource(corsConfigurationSource))
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
				.permitAll()
				.requestMatchers(HttpMethod.GET, "/api/products/**", "/api/categories/**")
				.permitAll()
				.requestMatchers(HttpMethod.POST, "/api/payments/webhook")
				.permitAll()
				.requestMatchers("/api/e2e/auth/**")
				.permitAll()
				// MCP server (optional, disabled by default). When enabled, it must never
				// be public.
				.requestMatchers("/mcp", "/mcp/**")
				.hasAnyAuthority("ROLE_USER", "ROLE_ADMIN", "SCOPE_shopstack.read", "SCOPE_shopstack.write")
				.anyRequest()
				.authenticated())
			.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
				.authenticationEntryPoint(securityAuthenticationEntryPoint())
				.accessDeniedHandler(securityAccessDeniedHandler()));
		return http.build();
	}

	@Bean
	AuthenticationEntryPoint securityAuthenticationEntryPoint() {
		return (request, response, authException) -> {
			log.warn("security_event=authentication_failed method={} path={}", request.getMethod(),
					request.getRequestURI());
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType("application/problem+json");
			response.getWriter()
				.write("{\"type\":\"about:blank\",\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"Authentication is required.\",\"code\":\"unauthorized\"}");
		};
	}

	@Bean
	AccessDeniedHandler securityAccessDeniedHandler() {
		return (request, response, accessDeniedException) -> {
			log.warn("security_event=access_denied method={} path={}", request.getMethod(), request.getRequestURI());
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.setContentType("application/problem+json");
			response.getWriter()
				.write("{\"type\":\"about:blank\",\"title\":\"Forbidden\",\"status\":403,\"detail\":\"You do not have access to this resource.\",\"code\":\"forbidden\"}");
		};
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(CorsProperties corsProperties) {
		List<String> origins = Arrays.stream(corsProperties.allowedOrigins().split(","))
			.map(String::trim)
			.filter(origin -> !origin.isEmpty())
			.toList();
		if (origins.contains("*")) {
			throw new IllegalStateException(
					"app.cors.allowed-origins cannot contain '*' when credentials are allowed.");
		}
		CorsConfiguration configuration = new CorsConfiguration();
		configuration.setAllowedOrigins(origins);
		configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "If-Match",
				"X-Correlation-Id", "X-Webhook-Secret"));
		configuration.setExposedHeaders(List.of("ETag", "Location", "X-Correlation-Id"));
		configuration.setAllowCredentials(true);
		configuration.setMaxAge(3600L);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/api/**", configuration);
		return source;
	}

	/**
	 * Validates that the JWT audience contains the expected API audience.
	 */
	static final class AudienceValidator implements OAuth2TokenValidator<Jwt> {

		private final String audience;

		AudienceValidator(String audience) {
			this.audience = audience;
		}

		@Override
		public OAuth2TokenValidatorResult validate(Jwt token) {
			List<String> audiences = token.getAudience();
			if (audiences != null && audiences.contains(audience)) {
				return OAuth2TokenValidatorResult.success();
			}
			OAuth2Error error = new OAuth2Error("invalid_token", "Missing required audience", null);
			return OAuth2TokenValidatorResult.failure(error);
		}

	}

}
