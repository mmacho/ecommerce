package com.shopstack.identity.internal.application.bff.authenticate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.lang.reflect.Field;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentMatchers;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthenticateBffSession")
class AuthenticateBffSessionTest {

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final UserRepository users = mock(UserRepository.class);

	private final AuthenticateBffSession useCase = new AuthenticateBffSession(sessions, users);

	@Test
	@DisplayName("returns authentication for active session")
	void activeSession() {
		UserAccount user = new UserAccount("a@b.dev", "h", "Ana", UserRole.USER);
		setId(user, UUID.randomUUID());
		WebSession session = new WebSession(user.getId(), Instant.now().minusSeconds(10),
				Instant.now().plusSeconds(100), "127.0.0.1", "ua");
		setId(session, UUID.randomUUID());
		when(sessions.findByIdAndRevokedAtIsNullAndExpiresAtAfter(eq(session.getId()),
				ArgumentMatchers.any(Instant.class)))
			.thenReturn(Optional.of(session));
		when(users.findById(user.getId())).thenReturn(Optional.of(user));

		Optional<JwtAuthenticationToken> auth = useCase.execute(session.getId().toString());

		assertThat(auth).isPresent();
		assertThat(auth.get().getName()).isEqualTo(user.getId().toString());
	}

	@Test
	@DisplayName("invalid session id returns empty")
	void invalidSession() {
		assertThat(useCase.execute("not-a-uuid")).isEmpty();
	}

	private static void setId(Object target, UUID id) {
		try {
			Class<?> type = target.getClass();
			Field field = null;
			while (type != null && field == null) {
				try {
					field = type.getDeclaredField("id");
				}
				catch (NoSuchFieldException ignored) {
					type = type.getSuperclass();
				}
			}
			if (field == null) {
				throw new NoSuchFieldException("id");
			}
			field.setAccessible(true);
			field.set(target, id);
		}
		catch (Exception ex) {
			throw new RuntimeException(ex);
		}
	}

}
