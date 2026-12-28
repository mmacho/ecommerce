package com.shopstack.notifications.internal.listener;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommand;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommandHandler;
import com.shopstack.notifications.internal.domain.NotificationType;
import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Notification listener")
class NotificationListenerTest {

	@Mock
	private NotifyUserCommandHandler notifications;

	@InjectMocks
	private NotificationListener listener;

	@Test
	@DisplayName("creates order-created notification from event")
	void onOrderCreated_mapsEvent() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		OrderCreatedEvent event = new OrderCreatedEvent(orderId, userId, "user@shopstack.dev", new BigDecimal("25.50"),
				List.of(), Instant.parse("2026-01-01T00:00:00Z"));

		listener.onOrderCreated(event);

		ArgumentCaptor<NotifyUserCommand> captor = ArgumentCaptor.forClass(NotifyUserCommand.class);
		verify(notifications).handle(captor.capture());
		NotifyUserCommand command = captor.getValue();
		assertThat(command.userId()).isEqualTo(userId);
		assertThat(command.orderId()).isEqualTo(orderId);
		assertThat(command.type()).isEqualTo(NotificationType.ORDER_CREATED);
		assertThat(command.subject()).isEqualTo("Pedido recibido");
		assertThat(command.body()).contains("25.50");
		assertThat(command.email()).isEqualTo("user@shopstack.dev");
	}

	@Test
	@DisplayName("creates payment-succeeded notification from event")
	void onPaymentSucceeded_mapsEvent() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		PaymentSucceededEvent event = new PaymentSucceededEvent(UUID.randomUUID(), orderId, userId,
				"user@shopstack.dev", new BigDecimal("25.50"), Instant.parse("2026-01-01T00:00:00Z"));

		listener.onPaymentSucceeded(event);

		ArgumentCaptor<NotifyUserCommand> captor = ArgumentCaptor.forClass(NotifyUserCommand.class);
		verify(notifications).handle(captor.capture());
		NotifyUserCommand command = captor.getValue();
		assertThat(command.type()).isEqualTo(NotificationType.PAYMENT_SUCCEEDED);
		assertThat(command.subject()).isEqualTo("Pago confirmado");
		assertThat(command.body()).contains("25.50");
		assertThat(command.email()).isEqualTo("user@shopstack.dev");
	}

	@Test
	@DisplayName("creates payment-failed notification from event")
	void onPaymentFailed_mapsEvent() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		PaymentFailedEvent event = new PaymentFailedEvent(UUID.randomUUID(), orderId, userId, "user@shopstack.dev",
				new BigDecimal("25.50"), "declined", Instant.parse("2026-01-01T00:00:00Z"));

		listener.onPaymentFailed(event);

		ArgumentCaptor<NotifyUserCommand> captor = ArgumentCaptor.forClass(NotifyUserCommand.class);
		verify(notifications).handle(captor.capture());
		NotifyUserCommand command = captor.getValue();
		assertThat(command.type()).isEqualTo(NotificationType.PAYMENT_FAILED);
		assertThat(command.subject()).isEqualTo("Pago rechazado");
		assertThat(command.body()).contains("25.50").contains("declined");
		assertThat(command.email()).isEqualTo("user@shopstack.dev");
	}

}
