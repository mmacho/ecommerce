package com.shopstack.payments.internal.application.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Create payment intent command handler")
class CreatePaymentIntentCommandHandlerTest {

	@Mock
	private PaymentIntentCreator useCase;

	@InjectMocks
	private CreatePaymentIntentCommandHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		PaymentApi.CreatePaymentIntentCommand command = mock(PaymentApi.CreatePaymentIntentCommand.class);
		PaymentApi.PaymentIntentView view = mock(PaymentApi.PaymentIntentView.class);
		when(useCase.handle(command)).thenReturn(view);

		assertThat(handler.handle(command)).isSameAs(view);
	}

}
