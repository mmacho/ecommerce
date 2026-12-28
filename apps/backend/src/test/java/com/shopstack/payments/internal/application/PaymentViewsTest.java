package com.shopstack.payments.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Payment views")
class PaymentViewsTest {

	@Test
	@DisplayName("maps payment intent to view with null version as zero")
	void from_nullVersion_mapsToZero() {
		PaymentIntent intent = mock(PaymentIntent.class);
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
		when(intent.getId()).thenReturn(id);
		when(intent.getOrderId()).thenReturn(orderId);
		when(intent.getStatus()).thenReturn(PaymentStatus.PENDING);
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn(null);
		when(intent.getCreatedAt()).thenReturn(createdAt);
		when(intent.getVersion()).thenReturn(null);

		PaymentApi.PaymentIntentView view = PaymentViews.from(intent);

		assertThat(view.id()).isEqualTo(id);
		assertThat(view.orderId()).isEqualTo(orderId);
		assertThat(view.status()).isEqualTo("PENDING");
		assertThat(view.amount()).isEqualByComparingTo("10.00");
		assertThat(view.currency()).isEqualTo("EUR");
		assertThat(view.failureReason()).isNull();
		assertThat(view.createdAt()).isEqualTo(createdAt);
		assertThat(view.version()).isZero();
	}

	@Test
	@DisplayName("maps payment intent version when present")
	void from_withVersion_mapsVersion() {
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getId()).thenReturn(UUID.randomUUID());
		when(intent.getOrderId()).thenReturn(UUID.randomUUID());
		when(intent.getStatus()).thenReturn(PaymentStatus.SUCCEEDED);
		when(intent.getAmount()).thenReturn(new BigDecimal("1.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn("none");
		when(intent.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(intent.getVersion()).thenReturn(7L);

		assertThat(PaymentViews.from(intent).version()).isEqualTo(7L);
		assertThat(PaymentViews.from(intent).failureReason()).isEqualTo("none");
	}

}
