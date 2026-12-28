package com.shopstack.payments.internal.application.cancel;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentStatus;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment intent canceller")
class PaymentIntentCancellerTest {

	@Mock
	private PaymentIntentRepository repository;

	@InjectMocks
	private PaymentIntentCanceller canceller;

	@Test
	@DisplayName("cancels pending payment intent")
	void handle_pending_cancels() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getStatus()).thenReturn(PaymentStatus.PENDING);
		when(repository.findById(id)).thenReturn(Optional.of(intent));

		canceller.handle(new CancelPaymentIntentCommand(id));

		verify(intent).cancel();
	}

	@Test
	@DisplayName("ignores non-pending payment intent")
	void handle_nonPending_ignores() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000002");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getStatus()).thenReturn(PaymentStatus.SUCCEEDED);
		when(repository.findById(id)).thenReturn(Optional.of(intent));

		canceller.handle(new CancelPaymentIntentCommand(id));

		verify(intent, never()).cancel();
	}

	@Test
	@DisplayName("ignores missing payment intent")
	void handle_missing_noop() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000003");
		when(repository.findById(id)).thenReturn(Optional.empty());

		canceller.handle(new CancelPaymentIntentCommand(id));

		verify(repository).findById(id);
	}

}
