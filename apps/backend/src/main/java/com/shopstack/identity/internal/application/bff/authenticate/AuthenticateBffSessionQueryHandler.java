package com.shopstack.identity.internal.application.bff.authenticate;

import jakarta.validation.Valid;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class AuthenticateBffSessionQueryHandler {

	private final AuthenticateBffSession authenticateBffSession;

	public Optional<JwtAuthenticationToken> handle(@Valid AuthenticateBffSessionQuery command) {
		return authenticateBffSession.execute(command.sessionId());
	}

}
