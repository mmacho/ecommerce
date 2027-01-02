package com.shopstack.identity.internal.application.bff.logout;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("LogoutBffSessionCommandHandler")
class LogoutBffSessionCommandHandlerTest {

	private final LogoutBffSession useCase = mock(LogoutBffSession.class);

	private final LogoutBffSessionCommandHandler handler = new LogoutBffSessionCommandHandler(useCase);

	@Test
	@DisplayName("delegates to use case")
	void delegates() {
		LogoutBffSessionCommand command = new LogoutBffSessionCommand("sid");

		handler.handle(command);

		verify(useCase).execute("sid");
	}

}