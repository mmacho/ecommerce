package com.shopstack.identity.internal.application.bff.completecallback;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import com.shopstack.identity.internal.application.sync.ExternalUserSyncService;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CompleteBffCallbackCommandHandler {

	private final OidcBffClient oidcBffClient;

	private final ExternalUserSyncService externalUserSyncService;

	private final WebSessionRepository sessions;

	private final BffProperties properties;

	@Transactional
	public UUID handle(@Valid CompleteBffCallbackCommand command) {
		OidcBffClient.TokenClaims claims = oidcBffClient.exchangeCode(command.code(), command.expectedNonce(),
				command.codeVerifier());
		UserAccount user = externalUserSyncService.sync(claims.issuer(), claims.subject(), claims.email(),
				claims.name(), List.of(), claims.emailVerified());
		Instant now = Instant.now();
		Instant expiresAt = now.plusSeconds(Math.max(60, properties.sessionTtlSeconds()));
		WebSession session = new WebSession(user.getId(), now, expiresAt, command.ipAddress(),
				truncate(command.userAgent(), 512));
		return sessions.save(session).getId();
	}

	private static @Nullable String truncate(@Nullable String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max);
	}

}
