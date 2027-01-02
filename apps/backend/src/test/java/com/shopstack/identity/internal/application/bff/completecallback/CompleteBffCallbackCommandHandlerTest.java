package com.shopstack.identity.internal.application.bff.completecallback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompleteBffCallbackCommandHandler")
class CompleteBffCallbackCommandHandlerTest {

	private final CompleteBffCallback useCase = mock(CompleteBffCallback.class);

	private final CompleteBffCallbackCommandHandler handler = new CompleteBffCallbackCommandHandler(useCase);

	@Test
	@DisplayName("delegates to use case")
	void delegates() {
		UUID expected = UUID.randomUUID();
		CompleteBffCallbackCommand command = new CompleteBffCallbackCommand("code", "nonce", "verifier", "ip", "ua");
		when(useCase.execute("code", "nonce", "verifier", "ip", "ua")).thenReturn(expected);

		UUID result = handler.handle(command);

		assertThat(result).isEqualTo(expected);
		verify(useCase).execute("code", "nonce", "verifier", "ip", "ua");
	}

}