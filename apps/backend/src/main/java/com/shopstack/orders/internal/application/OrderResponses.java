package com.shopstack.orders.internal.application;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;

public final class OrderResponses {

	private OrderResponses() {
	}

	public static OrderResponse from(Order order) {
		return new OrderResponse(order.getId(), order.getStatus().name(), order.getTotal(), order.getPaymentIntentId(),
				order.getFailureReason(), order.getCreatedAt(),
				order.getItems().stream().map(OrderResponses::toLine).toList(),
				order.getVersion() == null ? 0L : order.getVersion());
	}

	private static OrderResponse.Line toLine(OrderItem item) {
		return new OrderResponse.Line(item.getProductId(), item.getProductName(), item.getQuantity(),
				item.getUnitPrice(), item.subtotal());
	}

}