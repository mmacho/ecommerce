package com.shopstack.identity.internal.application.bff.authenticate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthenticateBffSessionQueryHandler")
class AuthenticateBffSessionQueryHandlerTest {

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final UserRepository users = mock(UserRepository.class);

	private final AuthenticateBffSessionQueryHandler handler = new AuthenticateBffSessionQueryHandler(sessions, users);

	@Test
	@DisplayName("returns authentication for active session without mutating session")
	void authenticatesActiveSession() {
		UUID userId = UUID.randomUUID();
		Instant createdAt = Instant.now().minusSeconds(10);
		WebSession session = new WebSession(userId, createdAt, Instant.now().plusSeconds(100), "127.0.0.1", "ua");
		Instant lastSeenAt = session.getLastSeenAt();
		UserAccount user = new UserAccount("a@b.com", "hash", "A", UserRole.USER);
		when(sessions.findByIdAndRevokedAtIsNullAndExpiresAtAfter(eq(session.getId()), any()))
			.thenReturn(Optional.of(session));
		when(users.findById(userId)).thenReturn(Optional.of(user));

		Optional<JwtAuthenticationToken> auth = handler
			.handle(new AuthenticateBffSessionQuery(session.getId().toString()));

		assertThat(auth).isPresent();
		assertThat(session.getLastSeenAt()).isEqualTo(lastSeenAt);
	}

	@Test
	@DisplayName("returns empty for invalid session id")
	void rejectsInvalidId() {
		assertThat(handler.handle(new AuthenticateBffSessionQuery("not-a-uuid"))).isEmpty();
	}

}
