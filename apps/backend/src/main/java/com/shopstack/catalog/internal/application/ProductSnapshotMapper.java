package com.shopstack.catalog.internal.application;

import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.catalog.internal.domain.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductSnapshotMapper {

	public ProductSnapshot toSnapshot(Product product) {
		return new ProductSnapshot(product.getId(), product.getName(), product.getPrice(), product.getStock());
	}

}
