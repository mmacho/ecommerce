package com.shopstack.orders.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Order")
class OrderTest {

	@Test
	@DisplayName("creates pending order with total zero")
	void create_initializesOrder() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order order = Order.create(userId, "user@shopstack.dev", "idem-1");

		assertThat(order.getId()).isNotNull();
		assertThat(order.getUserId()).isEqualTo(userId);
		assertThat(order.getCustomerEmail()).isEqualTo("user@shopstack.dev");
		assertThat(order.getIdempotencyKey()).isEqualTo("idem-1");
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
		assertThat(order.getTotal()).isEqualByComparingTo("0.00");
		assertThat(order.getPaymentIntentId()).isNull();
		assertThat(order.getFailureReason()).isNull();
		assertThat(order.getItems()).isEmpty();
	}

	@Test
	@DisplayName("adds items and accumulates total")
	void addItem_updatesTotalAndItems() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");
		OrderItem first = new OrderItem(UUID.randomUUID(), "Keyboard", 2, new BigDecimal("10.00"));
		OrderItem second = new OrderItem(UUID.randomUUID(), "Mouse", 1, new BigDecimal("5.50"));

		order.addItem(first);
		order.addItem(second);

		assertThat(order.getItems()).containsExactly(first, second);
		assertThat(order.getTotal()).isEqualByComparingTo("25.50");
		assertThat(first.subtotal()).isEqualByComparingTo("20.00");
	}

	@Test
	@DisplayName("attaches payment intent")
	void attachPaymentIntent_setsId() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000010");

		order.attachPaymentIntent(paymentId);

		assertThat(order.getPaymentIntentId()).isEqualTo(paymentId);
	}

	@Test
	@DisplayName("marks pending order as paid")
	void markPaid_fromPending_setsPaid() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");

		order.markPaid();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
	}

	@Test
	@DisplayName("marks pending order as failed with reason")
	void markPaymentFailed_fromPending_setsFailed() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");

		order.markPaymentFailed("card_declined");

		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_FAILED);
		assertThat(order.getFailureReason()).isEqualTo("card_declined");
	}

	@Test
	@DisplayName("cancels pending order")
	void cancel_fromPending_setsCancelled() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");

		order.cancel();

		assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
		assertThat(order.getFailureReason()).isEqualTo("Cancelled by the customer");
	}

	@Test
	@DisplayName("rejects invalid transition when not pending")
	void transition_whenNotPending_throwsConflict() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");
		order.markPaid();

		assertThatThrownBy(order::cancel).isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("Cannot cancel order")
			.hasMessageContaining("PAID");
	}

	@Test
	@DisplayName("rejects mark paid when not pending")
	void markPaid_whenNotPending_throwsConflict() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");
		order.cancel();

		assertThatThrownBy(order::markPaid).isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("mark as paid");
	}

	@Test
	@DisplayName("rejects mark failed when not pending")
	void markPaymentFailed_whenNotPending_throwsConflict() {
		Order order = Order.create(UUID.randomUUID(), "user@shopstack.dev", "idem-1");
		order.markPaid();

		assertThatThrownBy(() -> order.markPaymentFailed("x")).isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("mark as failed");
	}

}
