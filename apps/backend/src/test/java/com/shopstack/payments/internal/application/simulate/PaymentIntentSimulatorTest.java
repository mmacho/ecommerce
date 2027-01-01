package com.shopstack.payments.internal.application.simulate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.PaymentOutcomeApplier;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentOutcome;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment intent simulator")
class PaymentIntentSimulatorTest {

	@Mock
	private PaymentIntentRepository repository;

	@Mock
	private PaymentOutcomeApplier outcomes;

	@InjectMocks
	private PaymentIntentSimulator simulator;

	@Test
	@DisplayName("rejects missing payment")
	void handle_missing_throwsNotFound() {
		UUID id = UUID.randomUUID();
		when(repository.findById(id)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> simulator
			.handle(new SimulatePaymentCommand(id, 0L, UUID.randomUUID(), false, "4111111111111111", "APPROVED")))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("rejects other user's payment without existence leak")
	void handle_otherUser_throwsNotFound() {
		UUID id = UUID.randomUUID();
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getUserId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000099"));
		when(repository.findById(id)).thenReturn(Optional.of(intent));

		assertThatThrownBy(() -> simulator.handle(new SimulatePaymentCommand(id, 0L,
				UUID.fromString("00000000-0000-0000-0000-000000000001"), false, "4111111111111111", "APPROVED")))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("rejects version mismatch")
	void handle_versionMismatch_throwsPreconditionFailed() {
		UUID id = UUID.randomUUID();
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getUserId()).thenReturn(userId);
		when(intent.getVersion()).thenReturn(2L);
		when(repository.findById(id)).thenReturn(Optional.of(intent));

		assertThatThrownBy(() -> simulator
			.handle(new SimulatePaymentCommand(id, 1L, userId, false, "4111111111111111", "APPROVED")))
			.isInstanceOf(ApiException.PreconditionFailed.class);
	}

	@Test
	@DisplayName("simulates and applies outcome for owner")
	void handle_owner_appliesOutcome() {
		UUID id = UUID.randomUUID();
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getUserId()).thenReturn(userId);
		when(intent.getVersion()).thenReturn(0L);
		when(repository.findById(id)).thenReturn(Optional.of(intent));
		PaymentApi.PaymentIntentView view = new PaymentApi.PaymentIntentView(id, UUID.randomUUID(), "SUCCEEDED",
				new BigDecimal("10.00"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L);
		when(outcomes.apply(eq(intent), any(PaymentOutcome.class))).thenReturn(view);

		PaymentApi.PaymentIntentView result = simulator
			.handle(new SimulatePaymentCommand(id, 0L, userId, false, "4111111111111111", "APPROVED"));

		assertThat(result.status()).isEqualTo("SUCCEEDED");
		verify(outcomes).apply(eq(intent), any(PaymentOutcome.class));
	}

}
