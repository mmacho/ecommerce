package com.shopstack.cart.internal.application.clearcart;

import static org.mockito.Mockito.verify;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Clear Cart Command Handler")
class ClearCartCommandHandlerTest {

	@Mock
	private CartClearer useCase;

	@InjectMocks
	private ClearCartCommandHandler handler;

	@Test
	void handle_delegates() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		handler.handle(new ClearCartCommand(userId));
		verify(useCase).clear(userId);
	}

}
