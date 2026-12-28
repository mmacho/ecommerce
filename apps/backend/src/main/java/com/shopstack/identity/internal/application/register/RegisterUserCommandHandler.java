package com.shopstack.identity.internal.application.register;

import com.shopstack.identity.internal.application.AuthResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class RegisterUserCommandHandler {

	private final RegisterUser useCase;

	public AuthResult handle(@Valid RegisterUserCommand command) {
		return useCase.handle(command);
	}

}
