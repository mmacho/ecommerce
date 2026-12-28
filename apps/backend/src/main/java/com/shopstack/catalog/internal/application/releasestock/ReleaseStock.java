package com.shopstack.catalog.internal.application.releasestock;

import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.domain.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReleaseStock {

	private final ProductFinder productFinder;

	@Transactional
	public void handle(ReleaseStockCommand command) {
		Product product = productFinder.byId(command.productId());
		product.release(command.quantity());
	}

}
