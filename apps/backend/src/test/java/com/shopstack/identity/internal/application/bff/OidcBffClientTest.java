package com.shopstack.identity.internal.application.bff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.shared.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(MockitoExtension.class)
@DisplayName("OidcBffClient")
class OidcBffClientTest {

	@Test
	@DisplayName("sanitizes returnTo")
	void sanitizesReturnTo() {
		assertThat(OidcBffClient.sanitizeReturnTo(null)).isEqualTo("/");
		assertThat(OidcBffClient.sanitizeReturnTo("https://evil.test")).isEqualTo("/");
		assertThat(OidcBffClient.sanitizeReturnTo("//evil")).isEqualTo("/");
		assertThat(OidcBffClient.sanitizeReturnTo("/cart")).isEqualTo("/cart");
	}

	@Test
	@DisplayName("generates random token and pkce challenge")
	void generatesTokenAndChallenge() {
		String token = OidcBffClient.randomToken(32);
		String challenge = OidcBffClient.codeChallenge(token);
		assertThat(token).isNotBlank();
		assertThat(challenge).isNotBlank().isNotEqualTo(token);
	}

	private static String fakeJwt(String payloadJson) {
		String header = Base64.getUrlEncoder()
			.withoutPadding()
			.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
		String payload = Base64.getUrlEncoder()
			.withoutPadding()
			.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
		return header + "." + payload + ".sig";
	}

	@Test
	@DisplayName("decodes jwt payload")
	void decodesJwtPayload() {
		String jwt = fakeJwt("{\"sub\":\"u1\",\"nonce\":\"n\"}");
		Map<String, Object> claims = OidcBffClient.decodeJwtPayload(jwt);
		assertThat(claims.get("sub")).isEqualTo("u1");
	}

	@Test
	@DisplayName("rejects invalid jwt payload")
	void rejectsInvalidJwt() {
		assertThatThrownBy(() -> OidcBffClient.decodeJwtPayload("bad")).isInstanceOf(ApiException.Unauthorized.class);
	}

	@Test
	@DisplayName("start fails when disabled")
	void startFailsWhenDisabled() {
		BffProperties props = new BffProperties(false, "", "", "", "", "", "shopstack_session", 28800, false);
		OidcBffClient client = new OidcBffClient(props, RestClient.create());
		assertThatThrownBy(() -> client.start("/")).isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("start fails when misconfigured")
	void startFailsWhenMisconfigured() {
		BffProperties props = new BffProperties(true, "", "", "", "", "", "shopstack_session", 28800, false);
		OidcBffClient client = new OidcBffClient(props, RestClient.create());
		assertThatThrownBy(() -> client.start("/")).isInstanceOf(ApiException.Conflict.class);
	}

	@Test
	@DisplayName("start builds authorization url")
	void startBuildsUrl() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com/", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess(
					"{\"authorization_endpoint\":\"https://issuer.example.com/auth\",\"token_endpoint\":\"https://issuer.example.com/token\"}",
					MediaType.APPLICATION_JSON));

		OidcBffClient.AuthStart start = client.start("/orders");

		assertThat(start.authorizationUrl()).contains("https://issuer.example.com/auth").contains("client_id=cid");
		assertThat(start.returnTo()).isEqualTo("/orders");
	}

	@Test
	@DisplayName("exchangeCode returns claims")
	void exchangeCodeReturnsClaims() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess(
					"{\"authorization_endpoint\":\"https://issuer.example.com/auth\",\"token_endpoint\":\"https://issuer.example.com/token\"}",
					MediaType.APPLICATION_JSON));
		String idToken = fakeJwt(
				"{\"sub\":\"logto-sub\",\"iss\":\"https://issuer.example.com\",\"nonce\":\"n1\",\"email\":\"a@b.com\",\"name\":\"A\",\"email_verified\":true}");
		server.expect(requestTo("https://issuer.example.com/token"))
			.andRespond(withSuccess("{\"id_token\":\"" + idToken + "\",\"access_token\":\"at\"}",
					MediaType.APPLICATION_JSON));

		OidcBffClient.TokenClaims claims = client.exchangeCode("code1", "n1", "verifier");

		assertThat(claims.subject()).isEqualTo("logto-sub");
		assertThat(claims.email()).isEqualTo("a@b.com");
	}

	@Test
	@DisplayName("exchangeCode rejects missing code")
	void exchangeCodeRejectsMissingCode() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		OidcBffClient client = new OidcBffClient(props, RestClient.create());
		assertThatThrownBy(() -> client.exchangeCode("", "n", "v")).isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("exchangeCode rejects nonce mismatch")
	void exchangeCodeRejectsNonceMismatch() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess(
					"{\"authorization_endpoint\":\"https://issuer.example.com/auth\",\"token_endpoint\":\"https://issuer.example.com/token\"}",
					MediaType.APPLICATION_JSON));
		String idToken = fakeJwt(
				"{\"sub\":\"logto-sub\",\"iss\":\"https://issuer.example.com\",\"nonce\":\"other\",\"email\":\"a@b.com\",\"name\":\"A\",\"email_verified\":true}");
		server.expect(requestTo("https://issuer.example.com/token"))
			.andRespond(withSuccess("{\"id_token\":\"" + idToken + "\",\"access_token\":\"at\"}",
					MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.exchangeCode("code1", "expected", "verifier"))
			.isInstanceOf(ApiException.Unauthorized.class);
	}

	@Test
	@DisplayName("exchangeCode rejects missing id_token")
	void exchangeCodeRejectsMissingIdToken() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess(
					"{\"authorization_endpoint\":\"https://issuer.example.com/auth\",\"token_endpoint\":\"https://issuer.example.com/token\"}",
					MediaType.APPLICATION_JSON));
		server.expect(requestTo("https://issuer.example.com/token"))
			.andRespond(withSuccess("{\"access_token\":\"at\"}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.exchangeCode("code1", "n1", "verifier"))
			.isInstanceOf(ApiException.Unauthorized.class);
	}

	@Test
	@DisplayName("exchangeCode rejects missing subject")
	void exchangeCodeRejectsMissingSubject() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess(
					"{\"authorization_endpoint\":\"https://issuer.example.com/auth\",\"token_endpoint\":\"https://issuer.example.com/token\"}",
					MediaType.APPLICATION_JSON));
		String idToken = fakeJwt("{\"iss\":\"https://issuer.example.com\",\"nonce\":\"n1\"}");
		server.expect(requestTo("https://issuer.example.com/token"))
			.andRespond(withSuccess("{\"id_token\":\"" + idToken + "\"}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.exchangeCode("code1", "n1", "verifier"))
			.isInstanceOf(ApiException.Unauthorized.class);
	}

	@Test
	@DisplayName("start fails when discovery misses endpoints")
	void startFailsWhenDiscoveryMissesEndpoints() {
		BffProperties props = new BffProperties(true, "https://issuer.example.com", "cid", "secret",
				"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);
		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		OidcBffClient client = new OidcBffClient(props, builder.build());
		server.expect(requestTo("https://issuer.example.com/.well-known/openid-configuration"))
			.andRespond(withSuccess("{\"authorization_endpoint\":\"https://issuer.example.com/auth\"}",
					MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> client.start("/")).isInstanceOf(ApiException.Conflict.class);
	}

}
