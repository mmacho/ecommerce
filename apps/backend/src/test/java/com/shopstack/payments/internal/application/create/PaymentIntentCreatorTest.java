package com.shopstack.payments.internal.application.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentStatus;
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
@DisplayName("Payment intent creator")
class PaymentIntentCreatorTest {

	@Mock
	private PaymentIntentRepository repository;

	@InjectMocks
	private PaymentIntentCreator creator;

	@Test
	@DisplayName("rejects non-positive amount")
	void handle_nonPositiveAmount_throws() {
		PaymentApi.CreatePaymentIntentCommand command = new PaymentApi.CreatePaymentIntentCommand(UUID.randomUUID(),
				UUID.randomUUID(), "u@x.com", new BigDecimal("0.00"), "idem-1");

		assertThatThrownBy(() -> creator.handle(command)).isInstanceOf(ApiException.BadRequest.class);
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("returns existing intent for same idempotency key")
	void handle_existingIdempotency_returnsExisting() {
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getId()).thenReturn(UUID.randomUUID());
		when(intent.getOrderId()).thenReturn(UUID.randomUUID());
		when(intent.getStatus()).thenReturn(PaymentStatus.PENDING);
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn(null);
		when(intent.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(intent.getVersion()).thenReturn(1L);
		when(repository.findByIdempotencyKey("idem-1")).thenReturn(Optional.of(intent));
		PaymentApi.CreatePaymentIntentCommand command = new PaymentApi.CreatePaymentIntentCommand(UUID.randomUUID(),
				UUID.randomUUID(), "u@x.com", new BigDecimal("10.00"), "idem-1");

		PaymentApi.PaymentIntentView view = creator.handle(command);

		assertThat(view.status()).isEqualTo("PENDING");
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("creates and saves new intent when no idempotency match")
	void handle_new_creates() {
		when(repository.findByIdempotencyKey("idem-2")).thenReturn(Optional.empty());
		when(repository.save(any(PaymentIntent.class))).thenAnswer(inv -> {
			PaymentIntent saved = inv.getArgument(0);
			PaymentIntent viewIntent = mock(PaymentIntent.class);
			when(viewIntent.getId()).thenReturn(saved.getId());
			when(viewIntent.getOrderId()).thenReturn(saved.getOrderId());
			when(viewIntent.getStatus()).thenReturn(PaymentStatus.PENDING);
			when(viewIntent.getAmount()).thenReturn(saved.getAmount());
			when(viewIntent.getCurrency()).thenReturn(saved.getCurrency());
			when(viewIntent.getFailureReason()).thenReturn(null);
			when(viewIntent.getCreatedAt()).thenReturn(saved.getCreatedAt());
			when(viewIntent.getVersion()).thenReturn(0L);
			return viewIntent;
		});
		PaymentApi.CreatePaymentIntentCommand command = new PaymentApi.CreatePaymentIntentCommand(UUID.randomUUID(),
				UUID.randomUUID(), "u@x.com", new BigDecimal("10.00"), "idem-2");

		PaymentApi.PaymentIntentView view = creator.handle(command);

		assertThat(view.status()).isEqualTo("PENDING");
		verify(repository).save(any(PaymentIntent.class));
	}

}
