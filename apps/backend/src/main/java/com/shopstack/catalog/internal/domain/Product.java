package com.shopstack.catalog.internal.domain;

import com.shopstack.shared.error.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "products", schema = "catalog")
public class Product extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotBlank
	@Size(max = 160)
	@Column(nullable = false, length = 160)
	private String name;

	@NotBlank
	@Size(max = 180)
	@Column(nullable = false, unique = true, length = 180)
	private String slug;

	@NotBlank
	@Size(max = 2000)
	@Column(nullable = false, length = 2000)
	private String description;

	@NotNull
	@DecimalMin(value = "0.01")
	@Digits(integer = 10, fraction = 2)
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Min(0)
	@Column(nullable = false)
	private int stock;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "category_id", nullable = false)
	private Category category;

	@Column(nullable = false)
	private boolean active;

	/**
	 * Optimistic locking guard. Two concurrent checkouts that read the same stock cannot
	 * both commit: the loser gets an {@code OptimisticLockingFailureException} and the
	 * whole order rolls back.
	 */
	public Product(String name, String slug, String description, BigDecimal price, int stock, Category category) {
		this.id = Uuids.v7();
		this.name = name;
		this.slug = slug;
		this.description = description;
		this.price = price;
		this.stock = stock;
		this.category = category;
		this.active = true;
	}

	public static Product create(String name, String slug, String description, BigDecimal price, int stock,
			Category category) {
		return new Product(name, slug, description, price, stock, category);
	}

	/**
	 * Decrements stock or fails with a domain conflict. Called inside the order
	 * transaction.
	 */
	public void reserve(int quantity) {
		if (quantity <= 0) {
			throw new ApiException.BadRequest("Quantity must be positive.");
		}
		if (stock < quantity) {
			throw new ApiException.Conflict(
					"Not enough stock for '%s': requested %d, available %d".formatted(name, quantity, stock));
		}
		this.stock -= quantity;
	}

	/** Compensates a previous reservation (payment failed or order cancelled). */
	public void release(int quantity) {
		if (quantity <= 0) {
			throw new ApiException.BadRequest("Quantity must be positive.");
		}
		this.stock += quantity;
	}

	public void updateDetails(String name, String description, BigDecimal price, int stock, Category category) {
		if (stock < 0) {
			throw new ApiException.BadRequest("Stock cannot be negative.");
		}
		this.name = name;
		this.description = description;
		this.price = price;
		this.stock = stock;
		this.category = category;
	}

	public void deactivate() {
		this.active = false;
	}

}
