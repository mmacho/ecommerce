package com.shopstack.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.BaseIT;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("Identity API Flow IT (behavior harness)")
class IdentityApiFlowIT extends BaseIT {

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void me_enforcesAuthAndReturnsCurrentUserProfile() throws Exception {
		String email = "me-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Identity User", UserRole.USER));
		String token = jwtService.issueAccessToken(user);

		HttpResponse<String> missingToken = get("/api/auth/me", null);
		assertEquals(401, missingToken.statusCode(), missingToken.body());

		HttpResponse<String> invalidToken = get("/api/auth/me", "not-a-jwt");
		assertEquals(401, invalidToken.statusCode(), invalidToken.body());

		HttpResponse<String> ok = get("/api/auth/me", token);
		assertEquals(200, ok.statusCode(), ok.body());
		assertThat(JsonPath.<String>read(ok.body(), "$.id")).isEqualTo(user.getId().toString());
		assertThat(JsonPath.<String>read(ok.body(), "$.email")).isEqualTo(email);
		assertThat(JsonPath.<String>read(ok.body(), "$.displayName")).isEqualTo("Identity User");
		assertThat(JsonPath.<String>read(ok.body(), "$.role")).isEqualTo("USER");
	}

	private HttpResponse<String> get(String path, @Nullable String token) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path)).GET();
		if (token != null) {
			builder.header("Authorization", "Bearer " + token);
		}
		return httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

}
