package com.shopstack.payments.internal.application.get;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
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
@DisplayName("Payment intent reader")
class PaymentIntentReaderTest {

	@Mock
	private PaymentIntentRepository repository;

	@InjectMocks
	private PaymentIntentReader reader;

	@Test
	@DisplayName("returns payment view for owner")
	void handle_owner_returnsView() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getUserId()).thenReturn(userId);
		when(intent.getId()).thenReturn(paymentId);
		when(intent.getOrderId()).thenReturn(UUID.randomUUID());
		when(intent.getStatus()).thenReturn(PaymentStatus.PENDING);
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn(null);
		when(intent.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(intent.getVersion()).thenReturn(0L);
		when(repository.findById(paymentId)).thenReturn(Optional.of(intent));

		PaymentApi.PaymentIntentView view = reader.handle(new GetPaymentIntentQuery(paymentId, userId, false));

		assertThat(view.id()).isEqualTo(paymentId);
	}

	@Test
	@DisplayName("returns payment view for admin")
	void handle_admin_returnsView() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getId()).thenReturn(paymentId);
		when(intent.getOrderId()).thenReturn(UUID.randomUUID());
		when(intent.getStatus()).thenReturn(PaymentStatus.PENDING);
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn(null);
		when(intent.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(intent.getVersion()).thenReturn(0L);
		when(repository.findById(paymentId)).thenReturn(Optional.of(intent));

		PaymentApi.PaymentIntentView view = reader
			.handle(new GetPaymentIntentQuery(paymentId, UUID.randomUUID(), true));

		assertThat(view.id()).isEqualTo(paymentId);
	}

	@Test
	@DisplayName("rejects missing payment")
	void handle_missing_throwsNotFound() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.findById(paymentId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> reader.handle(new GetPaymentIntentQuery(paymentId, UUID.randomUUID(), false)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("rejects other user's payment without existence leak")
	void handle_otherUser_throwsNotFound() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getUserId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000099"));
		when(repository.findById(paymentId)).thenReturn(Optional.of(intent));

		assertThatThrownBy(() -> reader.handle(
				new GetPaymentIntentQuery(paymentId, UUID.fromString("00000000-0000-0000-0000-000000000002"), false)))
			.isInstanceOf(ApiException.NotFound.class);
	}

}
