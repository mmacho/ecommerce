package com.shopstack.catalog.api;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Public API of the catalog module.
 *
 * <p>
 * Other modules may only use this interface (or the types in this package); entities and
 * repositories stay internal.
 */
public interface CatalogApi {

	/** Reserves stock atomically. Throws a conflict when there is not enough stock. */
	ProductSnapshot reserveStock(UUID productId, int quantity);

	/** Compensating operation used when an order is cancelled or its payment fails. */
	void releaseStock(UUID productId, int quantity);

	ProductSnapshot getProduct(UUID productId);

	record ProductSnapshot(UUID id, String name, BigDecimal price, int availableStock) {
	}

}
