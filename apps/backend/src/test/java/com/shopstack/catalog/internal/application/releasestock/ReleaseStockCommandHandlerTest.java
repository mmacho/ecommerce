package com.shopstack.catalog.internal.application.releasestock;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Release stock command handler")
class ReleaseStockCommandHandlerTest {

	@Mock
	private ReleaseStock useCase;

	@InjectMocks
	private ReleaseStockCommandHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		ReleaseStockCommand command = mock(ReleaseStockCommand.class);
		handler.handle(command);
		verify(useCase).handle(command);
	}

}
