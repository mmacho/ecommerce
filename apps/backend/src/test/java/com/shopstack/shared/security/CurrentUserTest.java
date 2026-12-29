package com.shopstack.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

@DisplayName("CurrentUser")
class CurrentUserTest {

	@Test
	@DisplayName("parses UUID subject as user identity")
	void from_uuidSubject_returnsUser() {
		UUID id = UUID.randomUUID();
		Jwt jwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject(id.toString())
			.claim("email", "u@test.dev")
			.claim("role", "USER")
			.build();

		CurrentUser user = CurrentUser.from(jwt);

		assertThat(user.id()).isEqualTo(id);
		assertThat(user.email()).isEqualTo("u@test.dev");
		assertThat(user.role()).isEqualTo("USER");
		assertThat(user.isAdmin()).isFalse();
	}

	@Test
	@DisplayName("falls back to system actor for non-UUID subject (M2M)")
	void from_nonUuidSubject_fallsBackToSystemActor() {
		Jwt jwt = Jwt.withTokenValue("t")
			.header("alg", "none")
			.subject("client-app-123")
			.claim("scope", "shopstack.read")
			.build();

		CurrentUser user = CurrentUser.from(jwt);

		assertThat(user.id()).isEqualTo(SystemActors.SYSTEM_USER_ID);
		assertThat(user.email()).isEqualTo("client-app-123");
		assertThat(user.role()).isEqualTo("M2M");
	}

	@Test
	@DisplayName("rejects missing subject")
	void from_missingSubject_throwsUnauthorized() {
		Jwt jwt = Jwt.withTokenValue("t").header("alg", "none").claim("role", "USER").build();

		assertThatThrownBy(() -> CurrentUser.from(jwt)).isInstanceOf(ApiException.Unauthorized.class);
	}

}
