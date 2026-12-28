package com.shopstack.catalog.internal.application.create;

import com.shopstack.catalog.internal.application.CategoryFinder;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductCreator {

	private final ProductRepository repository;

	private final CategoryFinder categoryFinder;

	@Transactional
	public Product create(String name, String slug, String description, BigDecimal price, int stock,
			String categorySlug) {
		if (repository.existsBySlug(slug)) {
			throw new ApiException.Conflict("A product with slug '%s' already exists".formatted(slug));
		}
		Category category = categoryFinder.bySlug(categorySlug);
		return repository.save(Product.create(name, slug, description, price, stock, category));
	}

}
