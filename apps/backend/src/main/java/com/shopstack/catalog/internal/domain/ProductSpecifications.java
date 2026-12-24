package com.shopstack.catalog.internal.domain;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Composable, typed query predicates for the catalog. Each method returns a small
 * {@link Specification} that can be combined with {@link #allOf} so every filter remains
 * independently testable and safe from SQL injection (no string-concatenated queries).
 */
public final class ProductSpecifications {

	private ProductSpecifications() {
	}

	public static Specification<Product> active() {
		return (root, query, cb) -> cb.isTrue(root.get(Product_.active));
	}

	public static Specification<Product> search(String term) {
		return (root, query, cb) -> {
			String pattern = "%" + term.toLowerCase(Locale.ROOT) + "%";
			jakarta.persistence.criteria.Expression<String> name = cb.lower(root.get(Product_.name));
			jakarta.persistence.criteria.Expression<String> description = cb.lower(root.get(Product_.description));
			return cb.or(cb.like(name, pattern), cb.like(description, pattern));
		};
	}

	public static Specification<Product> hasCategory(String categorySlug) {
		return (root, query, cb) -> cb.equal(root.join(Product_.category, JoinType.INNER).get(Category_.slug),
				categorySlug);
	}

	public static Specification<Product> priceAtLeast(BigDecimal minPrice) {
		return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get(Product_.price), minPrice);
	}

	public static Specification<Product> priceAtMost(BigDecimal maxPrice) {
		return (root, query, cb) -> cb.lessThanOrEqualTo(root.get(Product_.price), maxPrice);
	}

	public static Specification<Product> inStock() {
		return (root, query, cb) -> cb.greaterThan(root.get(Product_.stock), 0);
	}

	/** Combines the given specifications with AND, ignoring nulls/empties. */
	public static Specification<Product> allOf(List<Specification<Product>> specifications) {
		return (root, query, cb) -> {
			List<Predicate> predicates = new ArrayList<>(specifications.size());
			for (Specification<Product> specification : specifications) {
				Predicate predicate = specification.toPredicate(root, query, cb);
				if (predicate != null) {
					predicates.add(predicate);
				}
			}
			return cb.and(predicates.toArray(Predicate[]::new));
		};
	}

}