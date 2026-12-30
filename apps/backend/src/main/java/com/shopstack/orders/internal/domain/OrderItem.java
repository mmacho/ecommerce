package com.shopstack.orders.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
@Table(name = "order_items", schema = "orders")
public class OrderItem extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "order_id", nullable = false)
	private Order order;

	@NotNull
	@Column(name = "product_id", nullable = false)
	private UUID productId;

	@NotBlank
	@Size(max = 160)
	@Column(name = "product_name", nullable = false, length = 160)
	private String productName;

	@Positive
	@Column(nullable = false)
	private int quantity;

	@NotNull
	@DecimalMin(value = "0.01")
	@Digits(integer = 10, fraction = 2)
	@Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal unitPrice;

	public OrderItem(UUID productId, String productName, int quantity, BigDecimal unitPrice) {
		this.id = Uuids.v7();
		this.productId = productId;
		this.productName = productName;
		this.quantity = quantity;
		this.unitPrice = unitPrice;
	}

	void attachTo(Order order) {
		this.order = order;
	}

	public BigDecimal subtotal() {
		return unitPrice.multiply(BigDecimal.valueOf(quantity));
	}

}
