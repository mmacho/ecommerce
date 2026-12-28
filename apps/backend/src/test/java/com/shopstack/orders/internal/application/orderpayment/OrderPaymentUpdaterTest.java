package com.shopstack.orders.internal.application.orderpayment;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Order payment updater")
class OrderPaymentUpdaterTest {

	@Mock
	private OrderRepository repository;

	@Mock
	private CatalogApi catalog;

	@InjectMocks
	private OrderPaymentUpdater updater;

	@Test
	@DisplayName("marks pending order as paid")
	void markPaid_pendingOrder_marksPaid() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order order = mock(Order.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING_PAYMENT);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		updater.markPaid(new MarkOrderPaidCommand(UUID.randomUUID(), orderId, UUID.randomUUID(), "a@b.com",
				new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z")));

		verify(order).markPaid();
	}

	@Test
	@DisplayName("ignores paid event when order is not pending payment")
	void markPaid_nonPending_ignores() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Order order = mock(Order.class);
		when(order.getId()).thenReturn(orderId);
		when(order.getStatus()).thenReturn(OrderStatus.PAID);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		updater.markPaid(new MarkOrderPaidCommand(UUID.randomUUID(), orderId, UUID.randomUUID(), "a@b.com",
				new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z")));

		verify(order, never()).markPaid();
	}

	@Test
	@DisplayName("ignores paid event when order is unknown")
	void markPaid_unknownOrder_noop() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000003");
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.empty());

		updater.markPaid(new MarkOrderPaidCommand(UUID.randomUUID(), orderId, UUID.randomUUID(), "a@b.com",
				new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z")));

		verify(repository).findWithItemsById(orderId);
	}

	@Test
	@DisplayName("marks pending order as payment failed and releases stock")
	void markPaymentFailed_pendingOrder_releasesStock() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000004");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		Order order = mock(Order.class);
		OrderItem item = mock(OrderItem.class);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING_PAYMENT);
		when(order.getItems()).thenReturn(List.of(item));
		when(item.getProductId()).thenReturn(productId);
		when(item.getQuantity()).thenReturn(2);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		updater.markPaymentFailed(new MarkOrderPaymentFailedCommand(UUID.randomUUID(), orderId, UUID.randomUUID(),
				"a@b.com", new BigDecimal("10.00"), "declined", Instant.parse("2026-01-01T00:00:00Z")));

		verify(order).markPaymentFailed("declined");
		verify(catalog).releaseStock(productId, 2);
	}

	@Test
	@DisplayName("ignores failed event when order is not pending payment")
	void markPaymentFailed_nonPending_ignores() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000005");
		Order order = mock(Order.class);
		when(order.getId()).thenReturn(orderId);
		when(order.getStatus()).thenReturn(OrderStatus.CANCELLED);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		updater.markPaymentFailed(new MarkOrderPaymentFailedCommand(UUID.randomUUID(), orderId, UUID.randomUUID(),
				"a@b.com", new BigDecimal("10.00"), "declined", Instant.parse("2026-01-01T00:00:00Z")));

		verify(order, never()).markPaymentFailed("declined");
		verify(catalog, never()).releaseStock(any(), anyInt());
	}

	@Test
	@DisplayName("ignores failed event when order is unknown")
	void markPaymentFailed_unknownOrder_noop() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000006");
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.empty());

		updater.markPaymentFailed(new MarkOrderPaymentFailedCommand(UUID.randomUUID(), orderId, UUID.randomUUID(),
				"a@b.com", new BigDecimal("10.00"), "declined", Instant.parse("2026-01-01T00:00:00Z")));

		verify(catalog, never()).releaseStock(any(), anyInt());
	}

}
