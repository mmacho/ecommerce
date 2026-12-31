package com.shopstack.orders.internal.domain;

import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.error.ApiException;
import com.shopstack.shared.util.Uuids;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@IdClass(OrderId.class)
@Table(name = "orders", schema = "orders")
public class Order extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@Id
	@NotNull
	@Column(name = "partition_date", nullable = false)
	private LocalDate partitionDate;

	@NotNull
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@NotBlank
	@Email
	@Size(max = 200)
	@Column(name = "customer_email", nullable = false, length = 200)
	private String customerEmail;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private OrderStatus status;

	@NotNull
	@DecimalMin(value = "0.00")
	@Digits(integer = 10, fraction = 2)
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal total;

	@Column(name = "payment_intent_id", unique = true)
	private UUID paymentIntentId;

	@NotBlank
	@Size(max = 120)
	@Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
	private String idempotencyKey;

	@Size(max = 300)
	@Column(name = "failure_reason", length = 300)
	private String failureReason;

	@Getter(AccessLevel.NONE)
	@OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<@Valid OrderItem> items = new ArrayList<>();

	/**
	 * Guards status transitions against concurrent payment callbacks or user
	 * cancellation.
	 */
	private Order(UUID userId, String customerEmail, String idempotencyKey) {
		this.id = Uuids.v7();
		this.partitionDate = Uuids.partitionDateUtc(this.id);
		this.userId = userId;
		this.customerEmail = customerEmail;
		this.idempotencyKey = idempotencyKey;
		this.status = OrderStatus.PENDING_PAYMENT;
		this.total = BigDecimal.ZERO;
	}

	public static Order create(UUID userId, String customerEmail, String idempotencyKey) {
		return new Order(userId, customerEmail, idempotencyKey);
	}

	public void addItem(OrderItem item) {
		item.attachTo(this);
		items.add(item);
		total = total.add(item.subtotal());
	}

	public void attachPaymentIntent(UUID paymentIntentId) {
		this.paymentIntentId = paymentIntentId;
	}

	public void markPaid() {
		requirePending("mark as paid");
		this.status = OrderStatus.PAID;
	}

	public void markPaymentFailed(String reason) {
		requirePending("mark as failed");
		this.status = OrderStatus.PAYMENT_FAILED;
		this.failureReason = reason;
	}

	public void cancel() {
		requirePending("cancel");
		this.status = OrderStatus.CANCELLED;
		this.failureReason = "Cancelled by the customer";
	}

	private void requirePending(String action) {
		if (status != OrderStatus.PENDING_PAYMENT) {
			throw new ApiException.Conflict("Cannot %s order %s because it is %s".formatted(action, id, status));
		}
	}

	public List<OrderItem> getItems() {
		return Collections.unmodifiableList(items);
	}

}
