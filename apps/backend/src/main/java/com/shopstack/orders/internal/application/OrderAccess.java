package com.shopstack.orders.internal.application;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.shared.error.ApiException;
import com.shopstack.shared.util.Uuids;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public final class OrderAccess {

	private OrderAccess() {
	}

	public static Order findForRequester(OrderRepository orders, UUID orderId, UUID requesterId, boolean admin) {
		Order order = findById(orders, orderId)
			.orElseThrow(() -> new ApiException.NotFound("Order %s not found".formatted(orderId)));
		if (!admin && !order.getUserId().equals(requesterId)) {
			// 404 (not 403) to avoid confirming resource existence (BOLA/oracle
			// hardening).
			throw new ApiException.NotFound("Order %s not found".formatted(orderId));
		}
		return order;
	}

	public static Optional<Order> findById(OrderRepository orders, UUID orderId) {
		LocalDate partitionDate = Uuids.partitionDateUtcOrNull(orderId);
		if (partitionDate != null) {
			return orders.findWithItemsByIdAndPartitionDate(orderId, partitionDate);
		}
		return orders.findWithItemsById(orderId);
	}

}
