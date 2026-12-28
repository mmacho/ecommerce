package com.shopstack.cart.internal.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CartResponse(List<Line> items, int itemCount, BigDecimal total, long version) {

	public CartResponse {
		items = List.copyOf(items);
	}

	public record Line(UUID productId, String productName, BigDecimal unitPrice, int quantity, BigDecimal subtotal) {
	}
}
