package com.shopstack.payments.internal.application.get;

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
@DisplayName("Get payment intent query handler")
class GetPaymentIntentQueryHandlerTest {

	@Mock
	private PaymentIntentReader useCase;

	@InjectMocks
	private GetPaymentIntentQueryHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		GetPaymentIntentQuery query = mock(GetPaymentIntentQuery.class);
		PaymentApi.PaymentIntentView view = mock(PaymentApi.PaymentIntentView.class);
		when(useCase.handle(query)).thenReturn(view);
		assertThat(handler.handle(query)).isSameAs(view);
	}

}
