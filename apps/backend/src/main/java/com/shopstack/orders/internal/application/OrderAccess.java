package com.shopstack.orders.internal.application;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;

public final class OrderAccess {

	private OrderAccess() {
	}

	public static Order findForRequester(OrderRepository orders, UUID orderId, UUID requesterId, boolean admin) {
		Order order = orders.findWithItemsById(orderId)
			.orElseThrow(() -> new ApiException.NotFound("Order %s not found".formatted(orderId)));
		if (!admin && !order.getUserId().equals(requesterId)) {
			throw new ApiException.Forbidden("You cannot access another customer's order.");
		}
		return order;
	}

}