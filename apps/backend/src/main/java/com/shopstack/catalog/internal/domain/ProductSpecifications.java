package com.shopstack.catalog.internal.domain;

import jakarta.persistence.criteria.JoinType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.jpa.domain.Specification;

/**
 * Composable, type-safe filters. Each method returns an independent predicate so the
 * controller can combine only the filters that were actually sent by the client.
 */
public final class ProductSpecifications {

	private ProductSpecifications() {
	}

	public static Specification<Product> active() {
		return (root, query, cb) -> cb.isTrue(root.get("active"));
	}

	public static Specification<Product> search(String term) {
		return (root, query, cb) -> {
			String pattern = "%" + term.toLowerCase(Locale.ROOT) + "%";
			jakarta.persistence.criteria.Expression<String> name = cb.lower(root.get("name"));
			jakarta.persistence.criteria.Expression<String> description = cb.lower(root.get("description"));
			return cb.or(cb.like(name, pattern), cb.like(description, pattern));
		};
	}

	public static Specification<Product> hasCategory(String categorySlug) {
		return (root, query, cb) -> cb.equal(root.join("category", JoinType.INNER).get("slug"), categorySlug);
	}

	public static Specification<Product> priceAtLeast(BigDecimal minPrice) {
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("price"), minPrice);
	}

	public static Specification<Product> priceAtMost(BigDecimal maxPrice) {
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("price"), maxPrice);
	}

	public static Specification<Product> inStock() {
		return (root, query, cb) -> cb.greaterThan(root.get("stock"), 0);
	}

	/** Combines every non-null predicate with AND; an empty list matches everything. */
	public static Specification<Product> allOf(List<Specification<Product>> specs) {
		return specs.stream()
			.filter(Objects::nonNull)
			.reduce(Specification::and)
			.orElseGet(() -> (root, query, cb) -> cb.conjunction());
	}

}
