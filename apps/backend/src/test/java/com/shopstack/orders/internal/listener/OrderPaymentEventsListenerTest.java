package com.shopstack.orders.internal.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaidCommand;
import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaymentFailedCommand;
import com.shopstack.orders.internal.application.orderpayment.OrderPaymentCommandHandler;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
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
@DisplayName("Order payment events listener")
class OrderPaymentEventsListenerTest {

	@Mock
	private OrderPaymentCommandHandler handler;

	@InjectMocks
	private OrderPaymentEventsListener listener;

	@Test
	@DisplayName("maps payment succeeded event to mark-paid command")
	void onPaymentSucceeded_mapsEvent() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000020");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000030");
		Instant occurredAt = Instant.parse("2026-01-01T00:00:00Z");
		PaymentSucceededEvent event = new PaymentSucceededEvent(paymentId, orderId, userId, "user@shopstack.dev",
				new BigDecimal("25.50"), occurredAt);

		listener.onPaymentSucceeded(event);

		ArgumentCaptor<MarkOrderPaidCommand> captor = ArgumentCaptor.forClass(MarkOrderPaidCommand.class);
		verify(handler).handle(captor.capture());
		MarkOrderPaidCommand command = captor.getValue();
		assertThat(command.paymentIntentId()).isEqualTo(paymentId);
		assertThat(command.orderId()).isEqualTo(orderId);
		assertThat(command.userId()).isEqualTo(userId);
		assertThat(command.customerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(command.amount()).isEqualByComparingTo("25.50");
		assertThat(command.occurredAt()).isEqualTo(occurredAt);
	}

	@Test
	@DisplayName("maps payment failed event to mark-payment-failed command")
	void onPaymentFailed_mapsEvent() {
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000020");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000030");
		Instant occurredAt = Instant.parse("2026-01-01T00:00:00Z");
		PaymentFailedEvent event = new PaymentFailedEvent(paymentId, orderId, userId, "user@shopstack.dev",
				new BigDecimal("25.50"), "declined", occurredAt);

		listener.onPaymentFailed(event);

		ArgumentCaptor<MarkOrderPaymentFailedCommand> captor = ArgumentCaptor
			.forClass(MarkOrderPaymentFailedCommand.class);
		verify(handler).handle(captor.capture());
		MarkOrderPaymentFailedCommand command = captor.getValue();
		assertThat(command.paymentIntentId()).isEqualTo(paymentId);
		assertThat(command.orderId()).isEqualTo(orderId);
		assertThat(command.userId()).isEqualTo(userId);
		assertThat(command.customerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(command.amount()).isEqualByComparingTo("25.50");
		assertThat(command.reason()).isEqualTo("declined");
		assertThat(command.occurredAt()).isEqualTo(occurredAt);
	}

}
