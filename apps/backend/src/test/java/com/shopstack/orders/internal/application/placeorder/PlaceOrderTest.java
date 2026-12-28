package com.shopstack.orders.internal.application.placeorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("Place order")
class PlaceOrderTest {

	@Mock
	private OrderRepository repository;

	@Mock
	private CatalogApi catalog;

	@Mock
	private PaymentApi payments;

	@Mock
	private ApplicationEventPublisher events;

	@InjectMocks
	private PlaceOrder useCase;

	@Test
	@DisplayName("rejects missing idempotency key")
	void handle_missingIdempotencyKey_throwsBadRequest() {
		PlaceOrderCommand command = new PlaceOrderCommand(UUID.randomUUID(), "user@shopstack.dev", " ",
				List.of(new PlaceOrderCommand.Line(UUID.randomUUID(), 1)));

		assertThatThrownBy(() -> useCase.handle(command)).isInstanceOf(ApiException.BadRequest.class);
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("rejects null idempotency key")
	void handle_nullIdempotencyKey_throwsBadRequest() {
		PlaceOrderCommand command = new PlaceOrderCommand(UUID.randomUUID(), "user@shopstack.dev", null,
				List.of(new PlaceOrderCommand.Line(UUID.randomUUID(), 1)));

		assertThatThrownBy(() -> useCase.handle(command)).isInstanceOf(ApiException.BadRequest.class);
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("rejects empty order lines")
	void handle_emptyLines_throwsBadRequest() {
		PlaceOrderCommand command = new PlaceOrderCommand(UUID.randomUUID(), "user@shopstack.dev", "idem-1", List.of());

		assertThatThrownBy(() -> useCase.handle(command)).isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("replays existing order for same user")
	void handle_existingSameUser_replays() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order existing = mock(Order.class);
		when(existing.getUserId()).thenReturn(userId);
		when(repository.findByIdempotencyKey("idem-1")).thenReturn(Optional.of(existing));
		OrderResponse response = mock(OrderResponse.class);
		try (MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			responses.when(() -> OrderResponses.from(existing)).thenReturn(response);

			OrderResponse result = useCase.handle(new PlaceOrderCommand(userId, "user@shopstack.dev", "idem-1",
					List.of(new PlaceOrderCommand.Line(UUID.randomUUID(), 1))));

			assertThat(result).isSameAs(response);
			verify(repository, never()).save(any());
			verify(catalog, never()).reserveStock(any(), any(Integer.class));
			verify(payments, never()).createIntent(any());
			verify(events, never()).publishEvent(any());
		}
	}

	@Test
	@DisplayName("rejects idempotency key reused by another user")
	void handle_existingDifferentUser_throwsConflict() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order existing = mock(Order.class);
		when(existing.getUserId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000099"));
		when(repository.findByIdempotencyKey("idem-1")).thenReturn(Optional.of(existing));

		assertThatThrownBy(() -> useCase.handle(new PlaceOrderCommand(userId, "user@shopstack.dev", "idem-1",
				List.of(new PlaceOrderCommand.Line(UUID.randomUUID(), 1)))))
			.isInstanceOf(ApiException.Conflict.class);
	}

	@Test
	@DisplayName("places order, reserves merged quantities, creates payment and publishes event")
	void handle_newOrder_placesOrder() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000020");
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000030");
		PlaceOrderCommand command = new PlaceOrderCommand(userId, "user@shopstack.dev", "idem-1",
				List.of(new PlaceOrderCommand.Line(productId, 1), new PlaceOrderCommand.Line(productId, 2)));

		Order order = mock(Order.class);
		OrderItem item = mock(OrderItem.class);
		when(order.getId()).thenReturn(orderId);
		when(order.getTotal()).thenReturn(new BigDecimal("30.00"));
		when(order.getItems()).thenReturn(List.of(item));
		when(item.getProductId()).thenReturn(productId);
		when(item.getProductName()).thenReturn("Keyboard");
		when(item.getQuantity()).thenReturn(3);
		when(item.getUnitPrice()).thenReturn(new BigDecimal("10.00"));

		ProductSnapshot snapshot = new ProductSnapshot(productId, "Keyboard", new BigDecimal("10.00"), 10);
		when(catalog.reserveStock(productId, 3)).thenReturn(snapshot);
		when(repository.findByIdempotencyKey("idem-1")).thenReturn(Optional.empty());
		when(payments.createIntent(any(PaymentApi.CreatePaymentIntentCommand.class)))
			.thenReturn(new PaymentApi.PaymentIntentView(paymentId, orderId, "PENDING", new BigDecimal("30.00"), "EUR",
					null, Instant.parse("2026-01-01T00:00:00Z"), 0L));
		OrderResponse response = mock(OrderResponse.class);

		try (MockedStatic<Order> orderFactory = Mockito.mockStatic(Order.class);
				MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			orderFactory.when(() -> Order.create(userId, "user@shopstack.dev", "idem-1")).thenReturn(order);
			responses.when(() -> OrderResponses.from(order)).thenReturn(response);

			OrderResponse result = useCase.handle(command);

			assertThat(result).isSameAs(response);
		}

		verify(catalog).reserveStock(productId, 3);
		verify(repository).save(order);
		ArgumentCaptor<PaymentApi.CreatePaymentIntentCommand> paymentCaptor = ArgumentCaptor
			.forClass(PaymentApi.CreatePaymentIntentCommand.class);
		verify(payments).createIntent(paymentCaptor.capture());
		PaymentApi.CreatePaymentIntentCommand paymentCommand = paymentCaptor.getValue();
		assertThat(paymentCommand.orderId()).isEqualTo(orderId);
		assertThat(paymentCommand.userId()).isEqualTo(userId);
		assertThat(paymentCommand.customerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(paymentCommand.amount()).isEqualByComparingTo("30.00");
		assertThat(paymentCommand.idempotencyKey()).isEqualTo("pay-idem-1");
		verify(order).attachPaymentIntent(paymentId);

		ArgumentCaptor<OrderCreatedEvent> eventCaptor = ArgumentCaptor.forClass(OrderCreatedEvent.class);
		verify(events).publishEvent(eventCaptor.capture());
		OrderCreatedEvent event = eventCaptor.getValue();
		assertThat(event.orderId()).isEqualTo(orderId);
		assertThat(event.userId()).isEqualTo(userId);
		assertThat(event.customerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(event.total()).isEqualByComparingTo("30.00");
		assertThat(event.lines()).hasSize(1);
		OrderCreatedEvent.Line line = event.lines().get(0);
		assertThat(line.productId()).isEqualTo(productId);
		assertThat(line.productName()).isEqualTo("Keyboard");
		assertThat(line.quantity()).isEqualTo(3);
		assertThat(line.unitPrice()).isEqualByComparingTo("10.00");
		assertThat(event.occurredAt()).isNotNull();
	}

}
