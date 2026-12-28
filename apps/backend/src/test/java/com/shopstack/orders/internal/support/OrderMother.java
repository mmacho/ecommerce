package com.shopstack.orders.internal.support;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import java.math.BigDecimal;
import java.util.UUID;

public final class OrderMother {

	public static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	public static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	private OrderMother() {
	}

	public static Order pending(String idempotencyKey) {
		Order order = Order.create(USER_ID, "buyer@shopstack.dev", idempotencyKey);
		order.addItem(new OrderItem(PRODUCT_ID, "Keyboard", 2, new BigDecimal("50.00")));
		return order;
	}

	public static Order paid(String idempotencyKey) {
		Order order = pending(idempotencyKey);
		order.attachPaymentIntent(UUID.fromString("00000000-0000-0000-0000-000000000020"));
		order.markPaid();
		return order;
	}

}
