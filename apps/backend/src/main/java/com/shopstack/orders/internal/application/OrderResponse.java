package com.shopstack.orders.internal.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record OrderResponse(UUID id, String status, BigDecimal total, @Nullable UUID paymentIntentId,
		@Nullable String failureReason, Instant createdAt, List<Line> items, long version) {

	public OrderResponse {
		items = List.copyOf(items);
	}

	public record Line(UUID productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
	}
}
