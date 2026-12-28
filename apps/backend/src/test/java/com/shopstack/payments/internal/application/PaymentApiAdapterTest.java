package com.shopstack.payments.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.cancel.CancelPaymentIntentCommand;
import com.shopstack.payments.internal.application.cancel.CancelPaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.create.CreatePaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQuery;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQueryHandler;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment API adapter")
class PaymentApiAdapterTest {

	@Mock
	private CreatePaymentIntentCommandHandler createIntent;

	@Mock
	private GetPaymentIntentQueryHandler getIntent;

	@Mock
	private CancelPaymentIntentCommandHandler cancelIntent;

	@InjectMocks
	private PaymentApiAdapter adapter;

	@Test
	@DisplayName("delegates create intent")
	void createIntent_delegates() {
		PaymentApi.CreatePaymentIntentCommand command = new PaymentApi.CreatePaymentIntentCommand(UUID.randomUUID(),
				UUID.randomUUID(), "u@x.com", new BigDecimal("10.00"), "idem");
		PaymentApi.PaymentIntentView view = new PaymentApi.PaymentIntentView(UUID.randomUUID(), UUID.randomUUID(),
				"PENDING", new BigDecimal("10.00"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L);
		when(createIntent.handle(command)).thenReturn(view);

		assertThat(adapter.createIntent(command)).isSameAs(view);
	}

	@Test
	@DisplayName("delegates get intent with query")
	void getIntent_delegates() {
		UUID paymentId = UUID.randomUUID();
		UUID requesterId = UUID.randomUUID();
		PaymentApi.PaymentIntentView view = mock(PaymentApi.PaymentIntentView.class);
		when(getIntent.handle(any(GetPaymentIntentQuery.class))).thenReturn(view);

		assertThat(adapter.getIntent(paymentId, requesterId, true)).isSameAs(view);
		ArgumentCaptor<GetPaymentIntentQuery> captor = ArgumentCaptor.forClass(GetPaymentIntentQuery.class);
		verify(getIntent).handle(captor.capture());
		assertThat(captor.getValue().paymentIntentId()).isEqualTo(paymentId);
		assertThat(captor.getValue().userId()).isEqualTo(requesterId);
		assertThat(captor.getValue().admin()).isTrue();
	}

	@Test
	@DisplayName("delegates cancel intent")
	void cancelIntent_delegates() {
		UUID paymentId = UUID.randomUUID();

		adapter.cancelIntent(paymentId);

		ArgumentCaptor<CancelPaymentIntentCommand> captor = ArgumentCaptor.forClass(CancelPaymentIntentCommand.class);
		verify(cancelIntent).handle(captor.capture());
		assertThat(captor.getValue().paymentIntentId()).isEqualTo(paymentId);
	}

}
