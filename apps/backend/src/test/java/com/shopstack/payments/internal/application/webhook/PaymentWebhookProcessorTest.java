package com.shopstack.payments.internal.application.webhook;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.PaymentOutcomeApplier;
import com.shopstack.payments.internal.config.PaymentsProperties;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment webhook processor")
class PaymentWebhookProcessorTest {

	@Mock
	private PaymentIntentRepository repository;

	@Mock
	private PaymentOutcomeApplier outcomes;

	@Test
	@DisplayName("rejects invalid webhook secret")
	void handle_invalidSecret_throwsForbidden() {
		PaymentWebhookProcessor processor = new PaymentWebhookProcessor(repository, outcomes,
				new PaymentsProperties("expected"));

		assertThatThrownBy(
				() -> processor.handle(new HandleWebhookCommand("bad", UUID.randomUUID(), "SUCCEEDED", null)))
			.isInstanceOf(ApiException.Forbidden.class);
	}

	@Test
	@DisplayName("rejects missing payment")
	void handle_missingPayment_throwsNotFound() {
		UUID id = UUID.randomUUID();
		when(repository.findById(id)).thenReturn(Optional.empty());
		PaymentWebhookProcessor processor = new PaymentWebhookProcessor(repository, outcomes,
				new PaymentsProperties("secret"));

		assertThatThrownBy(() -> processor.handle(new HandleWebhookCommand("secret", id, "SUCCEEDED", null)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("applies approved outcome for succeeded webhook")
	void handle_succeeded_appliesApproved() {
		UUID id = UUID.randomUUID();
		PaymentIntent intent = mock(PaymentIntent.class);
		when(repository.findById(id)).thenReturn(Optional.of(intent));
		PaymentApi.PaymentIntentView view = new PaymentApi.PaymentIntentView(id, UUID.randomUUID(), "SUCCEEDED",
				new BigDecimal("10.00"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L);
		when(outcomes.apply(eq(intent), any(PaymentOutcome.class))).thenReturn(view);
		PaymentWebhookProcessor processor = new PaymentWebhookProcessor(repository, outcomes,
				new PaymentsProperties("secret"));

		PaymentApi.PaymentIntentView result = processor
			.handle(new HandleWebhookCommand("secret", id, "SUCCEEDED", null));

		assertThat(result.status()).isEqualTo("SUCCEEDED");
		ArgumentCaptor<PaymentOutcome> captor = ArgumentCaptor.forClass(PaymentOutcome.class);
		verify(outcomes).apply(eq(intent), captor.capture());
		assertThat(captor.getValue()).isInstanceOf(PaymentOutcome.Approved.class);
	}

	@Test
	@DisplayName("applies declined outcome with default reason when missing")
	void handle_failedWithoutReason_usesDefault() {
		UUID id = UUID.randomUUID();
		PaymentIntent intent = mock(PaymentIntent.class);
		when(repository.findById(id)).thenReturn(Optional.of(intent));
		when(outcomes.apply(eq(intent), any(PaymentOutcome.class)))
			.thenReturn(new PaymentApi.PaymentIntentView(id, UUID.randomUUID(), "FAILED", new BigDecimal("10.00"),
					"EUR", "Webhook reported a failure", Instant.parse("2026-01-01T00:00:00Z"), 0L));
		PaymentWebhookProcessor processor = new PaymentWebhookProcessor(repository, outcomes,
				new PaymentsProperties("secret"));

		processor.handle(new HandleWebhookCommand("secret", id, "FAILED", " "));

		ArgumentCaptor<PaymentOutcome> captor = ArgumentCaptor.forClass(PaymentOutcome.class);
		verify(outcomes).apply(eq(intent), captor.capture());
		assertThat(captor.getValue()).isInstanceOfSatisfying(PaymentOutcome.Declined.class,
				declined -> assertThat(declined.reason()).isEqualTo("Webhook reported a failure"));
	}

}
