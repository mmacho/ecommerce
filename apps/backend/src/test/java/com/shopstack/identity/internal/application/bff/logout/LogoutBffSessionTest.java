package com.shopstack.identity.internal.application.bff.logout;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.lang.reflect.Field;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
@DisplayName("LogoutBffSession")
class LogoutBffSessionTest {

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final LogoutBffSession useCase = new LogoutBffSession(sessions);

	@Test
	@DisplayName("revokes session when present")
	void revokes() {
		WebSession session = new WebSession(UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(60), "ip",
				"ua");
		setId(session, UUID.randomUUID());
		when(sessions.findById(session.getId())).thenReturn(Optional.of(session));

		useCase.execute(session.getId().toString());

		assertThat(session.getRevokedAt()).isNotNull();
	}

	@Test
	@DisplayName("ignores invalid session id")
	void invalid() {
		useCase.execute("bad");
		verify(sessions, never()).findById(any());
	}

	@Test
	@DisplayName("ignores null or blank session id")
	void blank() {
		useCase.execute(null);
		useCase.execute("   ");
		verify(sessions, never()).findById(any());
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
