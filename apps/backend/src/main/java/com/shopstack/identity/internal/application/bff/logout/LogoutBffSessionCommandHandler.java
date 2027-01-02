package com.shopstack.identity.internal.application.bff.logout;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class LogoutBffSessionCommandHandler {

	private final LogoutBffSession logoutBffSession;

	public void handle(@Valid LogoutBffSessionCommand command) {
		logoutBffSession.execute(command.sessionId());
	}

}
