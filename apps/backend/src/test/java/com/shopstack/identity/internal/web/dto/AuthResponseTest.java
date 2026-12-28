package com.shopstack.identity.internal.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.identity.internal.application.AuthResult;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Auth response")
class AuthResponseTest {

	@Test
	@DisplayName("maps auth result to bearer response")
	void from_mapsAuthResult() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		AuthResult result = new AuthResult("token-123", 3600L, userId, "user@shopstack.dev", "User", "USER");

		AuthResponse response = AuthResponse.from(result);

		assertThat(response.accessToken()).isEqualTo("token-123");
		assertThat(response.tokenType()).isEqualTo("Bearer");
		assertThat(response.expiresInSeconds()).isEqualTo(3600L);
		assertThat(response.user().id()).isEqualTo(userId);
		assertThat(response.user().email()).isEqualTo("user@shopstack.dev");
		assertThat(response.user().displayName()).isEqualTo("User");
		assertThat(response.user().role()).isEqualTo("USER");
	}

}
