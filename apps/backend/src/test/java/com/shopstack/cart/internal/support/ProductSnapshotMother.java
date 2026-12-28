package com.shopstack.cart.internal.support;

import com.shopstack.catalog.api.ProductSnapshot;
import java.math.BigDecimal;
import java.util.UUID;

public final class ProductSnapshotMother {

	public static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	private ProductSnapshotMother() {
	}

	public static ProductSnapshot keyboard(int availableStock) {
		return new ProductSnapshot(PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), availableStock);
	}

}
