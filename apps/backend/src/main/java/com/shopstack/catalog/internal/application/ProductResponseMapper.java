package com.shopstack.catalog.internal.application;

import com.shopstack.catalog.internal.domain.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductResponseMapper {

	public ProductResponse toResponse(Product product) {
		return new ProductResponse(product.getId(), product.getName(), product.getSlug(), product.getDescription(),
				product.getPrice(), product.getStock(), product.getCategory().getSlug(),
				product.getCategory().getName(), product.isActive(), product.getVersion());
	}

}
