package com.shopstack.identity.internal.application.login;

import com.shopstack.identity.internal.application.AuthResult;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class LoginUserQueryHandler {

	private final LoginUser useCase;

	public AuthResult handle(@Valid LoginUserQuery query) {
		return useCase.handle(query);
	}

}
