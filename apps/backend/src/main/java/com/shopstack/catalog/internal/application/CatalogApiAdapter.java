package com.shopstack.catalog.internal.application;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.catalog.internal.application.find.FindProductQuery;
import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
import com.shopstack.catalog.internal.application.releasestock.ReleaseStockCommand;
import com.shopstack.catalog.internal.application.releasestock.ReleaseStockCommandHandler;
import com.shopstack.catalog.internal.application.reservestock.ReserveStockCommand;
import com.shopstack.catalog.internal.application.reservestock.ReserveStockCommandHandler;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CatalogApiAdapter implements CatalogApi {

	private final FindProductQueryHandler getProductById;

	private final ReserveStockCommandHandler reserveStock;

	private final ReleaseStockCommandHandler releaseStock;

	@Override
	public ProductSnapshot reserveStock(UUID productId, int quantity) {
		return reserveStock.handle(new ReserveStockCommand(productId, quantity));
	}

	@Override
	public void releaseStock(UUID productId, int quantity) {
		releaseStock.handle(new ReleaseStockCommand(productId, quantity));
	}

	@Override
	public ProductSnapshot getProduct(UUID productId) {
		ProductResponse response = getProductById.handle(new FindProductQuery(productId));
		return new ProductSnapshot(response.id(), response.name(), response.price(), response.stock());
	}

}