package com.shopstack.identity.internal.application.login;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.AuthResult;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@DisplayName("Login User")
class LoginUserTest {

	private static final String EMAIL = "user@test.dev";

	private static final String PASSWORD = "Password123!";

	private static final String HASHED_PASSWORD = "hashed";

	private static final String TOKEN = "token";

	@Mock
	private UserRepository users;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@InjectMocks
	private LoginUser loginUser;

	@Test
	void handle_rejectsUnknownEmail() {
		when(users.findByEmailIgnoreCase("missing@test.dev")).thenReturn(Optional.empty());

		assertThatThrownBy(() -> loginUser.handle(new LoginUserQuery("missing@test.dev", PASSWORD)))
			.isInstanceOf(ApiException.BadRequest.class)
			.hasMessageContaining("Invalid email or password");
	}

	@Test
	void handle_rejectsWrongPassword() {
		UserAccount user = userAccount();
		when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches("wrong", HASHED_PASSWORD)).thenReturn(false);

		assertThatThrownBy(() -> loginUser.handle(new LoginUserQuery(EMAIL, "wrong")))
			.isInstanceOf(ApiException.BadRequest.class)
			.hasMessageContaining("Invalid email or password");
	}

	@Test
	void handle_returnsTokenForValidCredentials() {
		UserAccount user = userAccount();
		when(users.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
		when(passwordEncoder.matches(PASSWORD, HASHED_PASSWORD)).thenReturn(true);
		when(jwtService.issueAccessToken(user)).thenReturn(TOKEN);
		when(jwtService.ttlSeconds()).thenReturn(3600L);

		AuthResult result = loginUser.handle(new LoginUserQuery(EMAIL, PASSWORD));

		assertThat(result.accessToken()).isEqualTo(TOKEN);
		assertThat(result.email()).isEqualTo(EMAIL);
	}

	private static UserAccount userAccount() {
		return new UserAccount(EMAIL, HASHED_PASSWORD, "User", UserRole.USER);
	}

}
