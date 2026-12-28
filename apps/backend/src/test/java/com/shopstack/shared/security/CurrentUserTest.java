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
	@DisplayName("maps id, email and role from valid JWT")
	void from_validJwt_mapsIdEmailAndRole() {
		Jwt jwt = Jwt.withTokenValue("token")
			.header("alg", "none")
			.subject("00000000-0000-0000-0000-000000000001")
			.claim("email", "user@shopstack.dev")
			.claim("role", "CUSTOMER")
			.build();

		CurrentUser user = CurrentUser.from(jwt);

		assertThat(user.id()).isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000001"));
		assertThat(user.email()).isEqualTo("user@shopstack.dev");
		assertThat(user.role()).isEqualTo("CUSTOMER");
		assertThat(user.isAdmin()).isFalse();
	}

	@Test
	@DisplayName("reports admin role")
	void from_adminRole_reportsAdmin() {
		Jwt jwt = Jwt.withTokenValue("token")
			.header("alg", "none")
			.subject("00000000-0000-0000-0000-000000000001")
			.claim("email", "admin@shopstack.dev")
			.claim("role", "ADMIN")
			.build();

		CurrentUser user = CurrentUser.from(jwt);

		assertThat(user.isAdmin()).isTrue();
	}

	@Test
	@DisplayName("rejects missing subject with Unauthorized")
	void from_missingSubject_throwsUnauthorized() {
		Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("email", "user@shopstack.dev").build();

		assertThatThrownBy(() -> CurrentUser.from(jwt)).isInstanceOf(ApiException.Unauthorized.class)
			.hasMessageContaining("Invalid authenticated principal");
	}

	@Test
	@DisplayName("rejects invalid subject with Unauthorized")
	void from_invalidSubject_throwsUnauthorized() {
		Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").subject("not-a-uuid").build();

		assertThatThrownBy(() -> CurrentUser.from(jwt)).isInstanceOf(ApiException.Unauthorized.class)
			.hasMessageContaining("Invalid authenticated principal");
	}

}
