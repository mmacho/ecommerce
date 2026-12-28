package com.shopstack.catalog.internal.application.find;

import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductFinder {

	private final ProductRepository repository;

	public Product activeById(UUID productId) {

		return repository.findWithCategoryById(productId)
			.filter(Product::isActive)
			.orElseThrow(() -> new ApiException.NotFound("Product %s not found".formatted(productId)));
	}

	public Product byId(UUID productId) {

		return repository.findWithCategoryById(productId)
			.orElseThrow(() -> new ApiException.NotFound("Product %s not found".formatted(productId)));
	}

}
