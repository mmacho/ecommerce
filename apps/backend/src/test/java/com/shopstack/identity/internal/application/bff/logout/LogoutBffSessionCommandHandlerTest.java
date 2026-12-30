package com.shopstack.identity.internal.application.bff.logout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("LogoutBffSessionCommandHandler")
class LogoutBffSessionCommandHandlerTest {

	private final WebSessionRepository sessions = mock(WebSessionRepository.class);

	private final LogoutBffSessionCommandHandler handler = new LogoutBffSessionCommandHandler(sessions);

	@Test
	@DisplayName("revokes existing session")
	void revokes() {
		UUID id = UUID.randomUUID();
		WebSession session = new WebSession(UUID.randomUUID(), Instant.now(), Instant.now().plusSeconds(100), null,
				null);
		when(sessions.findById(id)).thenReturn(Optional.of(session));

		handler.handle(new LogoutBffSessionCommand(id.toString()));

		assertThat(session.getRevokedAt()).isNotNull();
	}

	@Test
	@DisplayName("ignores invalid id")
	void ignoresInvalid() {
		handler.handle(new LogoutBffSessionCommand("bad"));
		handler.handle(new LogoutBffSessionCommand(null));
		handler.handle(new LogoutBffSessionCommand(" "));
		handler.handle(new LogoutBffSessionCommand(UUID.randomUUID().toString()));
	}

}
