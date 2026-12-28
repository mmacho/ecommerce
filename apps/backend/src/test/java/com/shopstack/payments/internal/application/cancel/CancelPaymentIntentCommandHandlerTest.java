package com.shopstack.payments.internal.application.cancel;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cancel payment intent command handler")
class CancelPaymentIntentCommandHandlerTest {

	@Mock
	private PaymentIntentCanceller useCase;

	@InjectMocks
	private CancelPaymentIntentCommandHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		CancelPaymentIntentCommand command = mock(CancelPaymentIntentCommand.class);

		handler.handle(command);

		verify(useCase).handle(command);
	}

}
