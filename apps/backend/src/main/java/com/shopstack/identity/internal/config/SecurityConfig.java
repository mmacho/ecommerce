package com.shopstack.identity.internal.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.shared.security.SecurityMetrics;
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
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtTypeValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import com.shopstack.identity.internal.application.bff.authenticate.AuthenticateBffSessionQueryHandler;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.CrossOriginResourcePolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
@EnableConfigurationProperties({ AdminBootstrapProperties.class, SecurityProperties.class, CorsProperties.class,
		M2mProperties.class, BffProperties.class, E2eAuthProperties.class })
public class SecurityConfig {

	private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

	@Bean
	static RoleHierarchy roleHierarchy() {
		return RoleHierarchyImpl.fromHierarchy(UserRole.roleHierarchy());
	}

	@Bean
	SessionCookieAuthenticationFilter sessionCookieAuthenticationFilter(BffProperties bffProperties,
			AuthenticateBffSessionQueryHandler authenticateBffSessionQueryHandler) {
		return new SessionCookieAuthenticationFilter(bffProperties, authenticateBffSessionQueryHandler);
	}

	@Bean
	CookieCsrfFilter cookieCsrfFilter(BffProperties bffProperties) {
		return new CookieCsrfFilter(bffProperties);
	}

	@Bean
	FilterRegistrationBean<SessionCookieAuthenticationFilter> sessionCookieAuthenticationFilterRegistration(
			SessionCookieAuthenticationFilter filter) {
		FilterRegistrationBean<SessionCookieAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setEnabled(false);
		return registration;
	}

	@Bean
	FilterRegistrationBean<CookieCsrfFilter> cookieCsrfFilterRegistration(CookieCsrfFilter filter) {
		FilterRegistrationBean<CookieCsrfFilter> registration = new FilterRegistrationBean<>(filter);
		registration.setEnabled(false);
		return registration;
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
	JwtDecoder jwtDecoder(SecretKey secretKey, SecurityProperties securityProperties, M2mProperties m2mProperties,
			ExternalUserSyncService externalUserSyncService) {
		NimbusJwtDecoder shopstackDecoder = NimbusJwtDecoder.withSecretKey(secretKey)
			.macAlgorithm(MacAlgorithm.HS256)
			.build();
		OAuth2TokenValidator<Jwt> shopstackValidator = new DelegatingOAuth2TokenValidator<>(
				new JwtIssuerValidator(securityProperties.jwtIssuer()), new JwtTimestampValidator(),
				new AudienceValidator(securityProperties.jwtAudience()));
		shopstackDecoder.setJwtValidator(shopstackValidator);
		if (!m2mProperties.enabled()) {
			log.warn("M2M/OIDC trust disabled: only internal HS256 tokens accepted");
			return shopstackDecoder;
		}
		log.info("M2M/OIDC trust enabled issuer={}", m2mProperties.issuer());
		NimbusJwtDecoder m2mDecoder = buildM2mDecoder(m2mProperties);
		m2mDecoder.setJwtValidator(buildM2mValidator(m2mProperties));
		return token -> {
			try {
				return shopstackDecoder.decode(token);
			}
			catch (JwtException ex) {
				try {
					Jwt decoded = m2mDecoder.decode(token);
					return resolveExternalUser(decoded, externalUserSyncService);
				}
				catch (JwtException ex2) {
					log.warn("M2M token decode failed: {}", ex2.getMessage());
					throw ex2;
				}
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
			String email = jwt.getClaimAsString("email");
			String name = jwt.getClaimAsString("name");
			String username = jwt.getClaimAsString("username");
			return (email == null || email.isBlank()) && (name == null || name.isBlank())
					&& (username == null || username.isBlank());
		}
		if (subject.equals(clientId) || "client_credentials".equals(jwt.getClaimAsString("grant_type"))) {
			return true;
		}
		String email = jwt.getClaimAsString("email");
		String name = jwt.getClaimAsString("name");
		String username = jwt.getClaimAsString("username");
		boolean hasRoles = !extractRoles(jwt).isEmpty();
		boolean hasProfile = (email != null && !email.isBlank()) || (name != null && !name.isBlank())
				|| (username != null && !username.isBlank());
		return !hasRoles && !hasProfile;
	}

	static NimbusJwtDecoder buildM2mDecoder(M2mProperties m2mProperties) {
		// Accept Logto/OIDC access tokens (typ=at+jwt, RFC 9068) and plain JWT.
		// Signature/iss/aud/exp are validated by configured validators in jwtDecoder().
		return NimbusJwtDecoder.withIssuerLocation(m2mProperties.issuer()).build();
	}

	static OAuth2TokenValidator<Jwt> buildM2mValidator(M2mProperties m2mProperties) {
		OAuth2TokenValidator<Jwt> issuer = new JwtIssuerValidator(m2mProperties.issuer());
		OAuth2TokenValidator<Jwt> timestamps = new JwtTimestampValidator();
		OAuth2TokenValidator<Jwt> audienceValidator = new AudienceValidator(m2mProperties.audience());
		OAuth2TokenValidator<Jwt> typeValidator = new JwtTypeValidator("at+jwt", "JWT");
		return new DelegatingOAuth2TokenValidator<>(issuer, timestamps, audienceValidator, typeValidator);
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
	@SuppressWarnings("java:S4502") // Stateless JWT bearer-token API; no cookie/session
									// auth.
	SecurityFilterChain apiSecurity(HttpSecurity http, CorsConfigurationSource corsConfigurationSource,
			JwtAuthenticationConverter jwtAuthenticationConverter, SecurityMetrics securityMetrics,
			SessionCookieAuthenticationFilter sessionCookieAuthenticationFilter, CookieCsrfFilter cookieCsrfFilter,
			E2eAuthProperties e2eAuthProperties) throws Exception {
		BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();
		BearerTokenAccessDeniedHandler bearerDeniedHandler = new BearerTokenAccessDeniedHandler();
		http
			// CORP same-origin: browser traffic reaches backend via Vercel same-origin
			// /api rewrite (see vercel.json). Revisit if frontend calls Render directly
			// cross-origin.
			.headers(headers -> headers.crossOriginResourcePolicy(
					corp -> corp.policy(CrossOriginResourcePolicyHeaderWriter.CrossOriginResourcePolicy.SAME_ORIGIN)))
			.csrf(AbstractHttpConfigurer::disable)
			.cors(cors -> cors.configurationSource(corsConfigurationSource))
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.addFilterBefore(sessionCookieAuthenticationFilter, BearerTokenAuthenticationFilter.class)
			.addFilterAfter(cookieCsrfFilter, SessionCookieAuthenticationFilter.class)
			.authorizeHttpRequests(auth -> {
				auth.requestMatchers("/actuator/health", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
					.permitAll()
					.requestMatchers(HttpMethod.GET, "/api/products/**", "/api/categories/**")
					.permitAll()
					.requestMatchers(HttpMethod.POST, "/api/payments/webhook")
					.permitAll()
					.requestMatchers("/api/auth/**")
					.permitAll();
				if (e2eAuthProperties.enabled()) {
					// Defense-in-depth: allow E2E auth endpoint only when the feature is
					// enabled.
					auth.requestMatchers("/api/e2e/auth/**").permitAll();
				}
				// MCP server (optional, disabled by default). When enabled, it must never
				// be public.
				auth.requestMatchers("/mcp", "/mcp/**")
					.hasAnyAuthority("ROLE_USER", "ROLE_ADMIN", "SCOPE_shopstack.read", "SCOPE_shopstack.write")
					.anyRequest()
					.authenticated();
			})
			.exceptionHandling(ex -> ex.authenticationEntryPoint((request, response, authException) -> {
				securityMetrics.authenticationFailure();
				bearerEntryPoint.commence(request, response, authException);
			}).accessDeniedHandler((request, response, accessDeniedException) -> {
				securityMetrics.accessDenied();
				bearerDeniedHandler.handle(request, response, accessDeniedException);
			}))
			.oauth2ResourceServer(
					oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
		return http.build();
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
				"X-Correlation-Id", "X-Webhook-Secret", "X-XSRF-TOKEN"));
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
