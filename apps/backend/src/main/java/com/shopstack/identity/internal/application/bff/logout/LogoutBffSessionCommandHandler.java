package com.shopstack.identity.internal.application.bff.logout;

import com.shopstack.identity.internal.domain.WebSessionRepository;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class LogoutBffSessionCommandHandler {

	private final WebSessionRepository sessions;

	@Transactional
	public void handle(@Valid LogoutBffSessionCommand command) {
		String sessionId = command.sessionId();
		if (sessionId == null || sessionId.isBlank()) {
			return;
		}
		try {
			UUID id = UUID.fromString(sessionId);
			sessions.findById(id).ifPresent(session -> session.revoke(Instant.now()));
		}
		catch (IllegalArgumentException ignored) {
			// invalid cookie value; ignore
		}
	}

}
