package com.shopstack.notifications.internal.application.notifyuser;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class NotifyUserCommandHandler {

	private final NotifyUser useCase;

	public void handle(@Valid NotifyUserCommand command) {
		useCase.handle(command);
	}

}
