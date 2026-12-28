package com.shopstack.cart.internal.support;

import com.shopstack.cart.internal.domain.Cart;
import java.math.BigDecimal;
import java.util.UUID;

public final class CartMother {

	public static final UUID DEFAULT_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	public static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	public static final UUID PRODUCT_ID_2 = UUID.fromString("00000000-0000-0000-0000-000000000011");

	private CartMother() {
	}

	public static Cart emptyForDefaultUser() {
		return Cart.forUser(DEFAULT_USER_ID);
	}

	public static Cart withKeyboardItem(int quantity) {
		Cart cart = emptyForDefaultUser();
		cart.addItem(PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), quantity);
		return cart;
	}

}
