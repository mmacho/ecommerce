package com.shopstack.identity.internal.application.bff.logout;

import com.shopstack.identity.internal.domain.WebSessionRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LogoutBffSession {

	private final WebSessionRepository sessions;

	@Transactional
	public void execute(@Nullable String sessionId) {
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
