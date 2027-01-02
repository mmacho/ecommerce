package com.shopstack.identity.internal.application.bff.completecallback;

import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CompleteBffCallbackCommandHandler {

	private final CompleteBffCallback completeBffCallback;

	public UUID handle(@Valid CompleteBffCallbackCommand command) {
		return completeBffCallback.execute(command.code(), command.expectedNonce(), command.codeVerifier(),
				command.ipAddress(), command.userAgent());
	}

}
