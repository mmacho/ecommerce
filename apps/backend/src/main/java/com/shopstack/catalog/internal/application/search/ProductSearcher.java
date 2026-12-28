package com.shopstack.catalog.internal.application.search;

import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.catalog.internal.domain.ProductSpecifications;
import com.shopstack.catalog.internal.application.ProductFilter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductSearcher {

	private final ProductRepository repository;

	public Page<Product> search(ProductFilter filter, Pageable pageable) {
		List<Specification<Product>> specs = new ArrayList<>();
		specs.add(ProductSpecifications.active());
		String q = filter.q();
		if (q != null && !q.isBlank()) {
			specs.add(ProductSpecifications.search(q.trim()));
		}
		String category = filter.category();
		if (category != null && !category.isBlank()) {
			specs.add(ProductSpecifications.hasCategory(category.trim()));
		}
		BigDecimal minPrice = filter.minPrice();
		if (minPrice != null) {
			specs.add(ProductSpecifications.priceAtLeast(minPrice));
		}
		BigDecimal maxPrice = filter.maxPrice();
		if (maxPrice != null) {
			specs.add(ProductSpecifications.priceAtMost(maxPrice));
		}
		if (Boolean.TRUE.equals(filter.inStock())) {
			specs.add(ProductSpecifications.inStock());
		}
		return repository.findAll(ProductSpecifications.allOf(specs), pageable);
	}

}
