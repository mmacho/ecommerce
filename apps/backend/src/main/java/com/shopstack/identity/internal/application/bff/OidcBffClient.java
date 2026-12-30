package com.shopstack.identity.internal.application.bff;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.shared.error.ApiException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Technical OIDC/PKCE collaborator for BFF auth flows. */
@Component
public class OidcBffClient {

	private static final SecureRandom RANDOM = new SecureRandom();

	private final BffProperties properties;

	private final RestClient restClient;

	@Autowired
	public OidcBffClient(BffProperties properties) {
		this(properties, RestClient.create());
	}

	OidcBffClient(BffProperties properties, RestClient restClient) {
		this.properties = properties;
		this.restClient = restClient;
	}

	public AuthStart start(String returnTo) {
		requireEnabled();
		Discovery discovery = discovery();
		String state = randomToken(32);
		String nonce = randomToken(32);
		String verifier = randomToken(64);
		String challenge = codeChallenge(verifier);
		String safeReturnTo = sanitizeReturnTo(returnTo);
		String redirect = properties.redirectUri();
		String scope = "openid profile email offline_access";
		String url = discovery.authorizationEndpoint() + "?response_type=code" + "&client_id="
				+ enc(properties.clientId()) + "&redirect_uri=" + enc(redirect) + "&scope=" + enc(scope) + "&state="
				+ enc(state) + "&nonce=" + enc(nonce) + "&code_challenge=" + enc(challenge)
				+ "&code_challenge_method=S256";
		return new AuthStart(url, state, nonce, verifier, safeReturnTo);
	}

	public TokenClaims exchangeCode(@Nullable String code, String expectedNonce, String verifier) {
		requireEnabled();
		if (code == null || code.isBlank()) {
			throw new ApiException.BadRequest("Missing authorization code.");
		}
		TokenResponse token = exchangeToken(discovery(), code, verifier);
		Map<String, Object> claims = decodeJwtPayload(requireIdToken(token));
		validateNonce(expectedNonce, asString(claims.get("nonce")));
		String subject = requireSubject(asString(claims.get("sub")));
		@Nullable String issuer = asString(claims.get("iss"));
		return new TokenClaims(issuer != null ? issuer : properties.issuer(), subject, asString(claims.get("email")),
				asString(claims.get("name")), Boolean.TRUE.equals(claims.get("email_verified")));
	}

	private TokenResponse exchangeToken(Discovery discovery, String code, String verifier) {
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "authorization_code");
		form.add("client_id", properties.clientId());
		form.add("client_secret", properties.clientSecret());
		form.add("code", code);
		form.add("redirect_uri", properties.redirectUri());
		form.add("code_verifier", verifier);
		TokenResponse token = restClient.post()
			.uri(URI.create(discovery.tokenEndpoint()))
			.contentType(MediaType.APPLICATION_FORM_URLENCODED)
			.body(form)
			.retrieve()
			.body(TokenResponse.class);
		if (token == null) {
			throw new ApiException.Unauthorized("OIDC token exchange failed.");
		}
		return token;
	}

	private static String requireIdToken(TokenResponse token) {
		if (token.idToken() == null || token.idToken().isBlank()) {
			throw new ApiException.Unauthorized("OIDC token exchange failed.");
		}
		return token.idToken();
	}

	private static void validateNonce(@Nullable String expectedNonce, @Nullable String actualNonce) {
		if (expectedNonce != null && !expectedNonce.isBlank() && !expectedNonce.equals(actualNonce)) {
			throw new ApiException.Unauthorized("Invalid OIDC nonce.");
		}
	}

	private static String requireSubject(@Nullable String subject) {
		if (subject == null || subject.isBlank()) {
			throw new ApiException.Unauthorized("OIDC subject missing.");
		}
		return subject;
	}

	private void requireEnabled() {
		if (!properties.enabled()) {
			throw new ApiException.NotFound("BFF auth is not enabled.");
		}
		if (isBlank(properties.issuer()) || isBlank(properties.clientId()) || isBlank(properties.clientSecret())
				|| isBlank(properties.redirectUri())) {
			throw new ApiException.Conflict("BFF auth is not configured.");
		}
	}

	private Discovery discovery() {
		String issuer = properties.issuer();
		while (issuer.endsWith("/")) {
			issuer = issuer.substring(0, issuer.length() - 1);
		}
		String url = issuer + "/.well-known/openid-configuration";
		Map<String, Object> body = restClient.get()
			.uri(URI.create(url))
			.retrieve()
			.body(new ParameterizedTypeReference<Map<String, Object>>() {
			});
		if (body == null) {
			throw new ApiException.Conflict("OIDC discovery failed.");
		}
		@Nullable String auth = asString(body.get("authorization_endpoint"));
		@Nullable String token = asString(body.get("token_endpoint"));
		@Nullable String endSession = asString(body.get("end_session_endpoint"));
		if (isBlank(auth) || isBlank(token)) {
			throw new ApiException.Conflict("OIDC discovery missing endpoints.");
		}
		return new Discovery(Objects.requireNonNull(auth), Objects.requireNonNull(token), endSession);
	}

	static Map<String, Object> decodeJwtPayload(String jwt) {
		try {
			String[] parts = jwt.split("\\.");
			if (parts.length < 2) {
				throw new IllegalArgumentException("Invalid JWT");
			}
			String json = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
			return JsonParserFactory.getJsonParser().parseMap(json);
		}
		catch (Exception ex) {
			throw new ApiException.Unauthorized("Invalid OIDC id_token.");
		}
	}

	static String codeChallenge(String verifier) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(verifier.getBytes(StandardCharsets.US_ASCII));
			return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
		}
		catch (Exception ex) {
			throw new IllegalStateException("Cannot compute PKCE challenge", ex);
		}
	}

	public static String randomToken(int bytes) {
		byte[] value = new byte[bytes];
		RANDOM.nextBytes(value);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
	}

	public static String sanitizeReturnTo(@Nullable String returnTo) {
		if (returnTo == null || returnTo.isBlank() || !returnTo.startsWith("/") || returnTo.startsWith("//")) {
			return "/";
		}
		return returnTo;
	}

	private static String enc(String value) {
		return URLEncoder.encode(Objects.requireNonNullElse(value, ""), StandardCharsets.UTF_8);
	}

	private static @Nullable String asString(@Nullable Object value) {
		return value == null ? null : String.valueOf(value);
	}

	private static boolean isBlank(@Nullable String value) {
		return value == null || value.isBlank();
	}

	public record AuthStart(String authorizationUrl, String state, String nonce, String codeVerifier, String returnTo) {
	}

	public record TokenClaims(String issuer, String subject, @Nullable String email, @Nullable String name,
			boolean emailVerified) {
	}

	public record Discovery(String authorizationEndpoint, String tokenEndpoint, @Nullable String endSessionEndpoint) {
	}

	public record TokenResponse(@JsonProperty("access_token") String accessToken,
			@JsonProperty("id_token") String idToken, @JsonProperty("refresh_token") String refreshToken,
			@JsonProperty("token_type") String tokenType) {
	}

}
