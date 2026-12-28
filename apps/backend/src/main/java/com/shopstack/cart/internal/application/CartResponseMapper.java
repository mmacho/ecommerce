package com.shopstack.cart.internal.application;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartItem;

public final class CartResponseMapper {

	private CartResponseMapper() {
	}

	public static CartResponse from(Cart cart) {
		long version = cart.getVersion() == null ? 0L : cart.getVersion();
		return new CartResponse(cart.getItems().stream().map(CartResponseMapper::toLine).toList(),
				cart.getItems().stream().mapToInt(CartItem::getQuantity).sum(), cart.total(), version);
	}

	private static CartResponse.Line toLine(CartItem item) {
		return new CartResponse.Line(item.getProductId(), item.getProductName(), item.getUnitPrice(),
				item.getQuantity(), item.subtotal());
	}

}