package com.shopstack.payments.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentOutcome;
import com.shopstack.payments.internal.domain.PaymentStatus;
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
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment outcome applier")
class PaymentOutcomeApplierTest {

	@Mock
	private ApplicationEventPublisher events;

	@InjectMocks
	private PaymentOutcomeApplier applier;

	@Test
	@DisplayName("returns current view when intent is already final")
	void apply_finalIntent_noop() {
		PaymentIntent intent = pendingIntent(PaymentStatus.SUCCEEDED);
		when(intent.getStatus()).thenReturn(PaymentStatus.SUCCEEDED);

		PaymentApi.PaymentIntentView view = applier.apply(intent, new PaymentOutcome.Approved("ref-1"));

		assertThat(view.status()).isEqualTo("SUCCEEDED");
		verify(intent, never()).markSucceeded(any());
		verify(events, never()).publishEvent(any());
	}

	@Test
	@DisplayName("applies approved outcome and publishes success event")
	void apply_approved_marksSucceeded() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000003");
		PaymentIntent intent = pendingIntent(PaymentStatus.PENDING);
		when(intent.getId()).thenReturn(id);
		when(intent.getOrderId()).thenReturn(orderId);
		when(intent.getUserId()).thenReturn(userId);
		when(intent.getCustomerEmail()).thenReturn("user@shopstack.dev");
		when(intent.getAmount()).thenReturn(new BigDecimal("20.00"));

		applier.apply(intent, new PaymentOutcome.Approved("ref-1"));

		verify(intent).markSucceeded("ref-1");
		ArgumentCaptor<PaymentSucceededEvent> captor = ArgumentCaptor.forClass(PaymentSucceededEvent.class);
		verify(events).publishEvent(captor.capture());
		PaymentSucceededEvent event = captor.getValue();
		assertThat(event.paymentId()).isEqualTo(id);
		assertThat(event.orderId()).isEqualTo(orderId);
		assertThat(event.userId()).isEqualTo(userId);
		assertThat(event.customerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(event.amount()).isEqualByComparingTo("20.00");
		assertThat(event.occurredAt()).isNotNull();
	}

	@Test
	@DisplayName("applies declined outcome and publishes failed event")
	void apply_declined_marksFailed() {
		PaymentIntent intent = pendingIntent(PaymentStatus.PENDING);
		stubFailureFields(intent);

		applier.apply(intent, new PaymentOutcome.Declined("card_declined"));

		verify(intent).markFailed("card_declined");
		ArgumentCaptor<PaymentFailedEvent> captor = ArgumentCaptor.forClass(PaymentFailedEvent.class);
		verify(events).publishEvent(captor.capture());
		assertThat(captor.getValue().reason()).isEqualTo("card_declined");
	}

	@Test
	@DisplayName("applies gateway error outcome with prefixed reason")
	void apply_gatewayError_marksFailedWithPrefix() {
		PaymentIntent intent = pendingIntent(PaymentStatus.PENDING);
		stubFailureFields(intent);

		applier.apply(intent, new PaymentOutcome.GatewayError("timeout"));

		verify(intent).markFailed("GATEWAY_ERROR: timeout");
		ArgumentCaptor<PaymentFailedEvent> captor = ArgumentCaptor.forClass(PaymentFailedEvent.class);
		verify(events).publishEvent(captor.capture());
		assertThat(captor.getValue().reason()).isEqualTo("GATEWAY_ERROR: timeout");
	}

	private static PaymentIntent pendingIntent(PaymentStatus status) {
		PaymentIntent intent = mock(PaymentIntent.class);
		when(intent.getStatus()).thenReturn(status);
		when(intent.getId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000001"));
		when(intent.getOrderId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000002"));
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
		when(intent.getCurrency()).thenReturn("EUR");
		when(intent.getFailureReason()).thenReturn(null);
		when(intent.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(intent.getVersion()).thenReturn(0L);
		return intent;
	}

	private static void stubFailureFields(PaymentIntent intent) {
		when(intent.getId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000001"));
		when(intent.getOrderId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000002"));
		when(intent.getUserId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000003"));
		when(intent.getCustomerEmail()).thenReturn("user@shopstack.dev");
		when(intent.getAmount()).thenReturn(new BigDecimal("10.00"));
	}

}
