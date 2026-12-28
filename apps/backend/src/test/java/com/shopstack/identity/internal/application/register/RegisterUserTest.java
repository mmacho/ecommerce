package com.shopstack.identity.internal.application.register;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.AuthResult;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.shared.error.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@DisplayName("Register User")
class RegisterUserTest {

	private static final String EMAIL = "user@test.dev";

	private static final String PASSWORD = "Password123!";

	private static final String HASHED_PASSWORD = "hashed";

	private static final String DISPLAY_NAME = "User";

	private static final String TOKEN = "token";

	@Mock
	private UserRepository users;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@InjectMocks
	private RegisterUser registerUser;

	@Test
	void handle_rejectsDuplicateEmail() {

		when(users.existsByEmailIgnoreCase(EMAIL)).thenReturn(true);

		assertThatThrownBy(() -> registerUser.handle(new RegisterUserCommand(EMAIL, PASSWORD, DISPLAY_NAME)))
			.isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("already exists");
	}

	@Test
	void handle_createsUserAndReturnsToken() {

		when(users.existsByEmailIgnoreCase(EMAIL)).thenReturn(false);
		when(passwordEncoder.encode(PASSWORD)).thenReturn(HASHED_PASSWORD);
		when(users.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));
		when(jwtService.issueAccessToken(any(UserAccount.class))).thenReturn(TOKEN);
		when(jwtService.ttlSeconds()).thenReturn(3600L);

		AuthResult result = registerUser.handle(new RegisterUserCommand(EMAIL, PASSWORD, DISPLAY_NAME));

		assertThat(result.accessToken()).isEqualTo(TOKEN);
		assertThat(result.email()).isEqualTo(EMAIL);
		assertThat(result.role()).isEqualTo("USER");
		verify(users).save(any(UserAccount.class));
	}

}
