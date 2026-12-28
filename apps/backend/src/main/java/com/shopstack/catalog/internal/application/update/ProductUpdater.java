package com.shopstack.catalog.internal.application.update;

import com.shopstack.catalog.internal.application.CategoryFinder;
import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductUpdater {

	private final ProductFinder productFinder;

	private final CategoryFinder categoryFinder;

	@Transactional
	public Product update(UUID productId, Long expectedVersion, String name, String description, BigDecimal price,
			int stock, String categorySlug) {
		Product product = productFinder.activeById(productId);
		if (!expectedVersion.equals(product.getVersion())) {
			throw new ApiException.PreconditionFailed(
					"Product %s version mismatch. Refresh the resource and retry.".formatted(productId));
		}
		Category category = categoryFinder.bySlug(categorySlug);
		product.updateDetails(name, description, price, stock, category);
		return product;
	}

}
