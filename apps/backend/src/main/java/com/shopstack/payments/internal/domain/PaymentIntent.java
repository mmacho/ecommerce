package com.shopstack.payments.internal.domain;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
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
@Table(name = "payment_intents", schema = "payments")
public class PaymentIntent extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotNull
	@Column(name = "order_id", nullable = false)
	private UUID orderId;

	@NotNull
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@NotBlank
	@Email
	@Size(max = 200)
	@Column(name = "customer_email", nullable = false, length = 200)
	private String customerEmail;

	@NotNull
	@DecimalMin(value = "0.01")
	@Digits(integer = 10, fraction = 2)
	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@NotBlank
	@Size(min = 3, max = 3)
	@Column(nullable = false, length = 3)
	private String currency;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentStatus status;

	@Size(max = 120)
	@Column(name = "provider_reference", length = 120)
	private String providerReference;

	@Size(max = 300)
	@Column(name = "failure_reason", length = 300)
	private String failureReason;

	@NotBlank
	@Size(max = 120)
	@Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
	private String idempotencyKey;

	private PaymentIntent(UUID orderId, UUID userId, String customerEmail, BigDecimal amount, String idempotencyKey) {
		this.id = Uuids.v7();
		this.orderId = orderId;
		this.userId = userId;
		this.customerEmail = customerEmail;
		this.amount = amount;
		this.currency = "EUR";
		this.status = PaymentStatus.PENDING;
		this.idempotencyKey = idempotencyKey;
	}

	public static PaymentIntent create(PaymentApi.CreatePaymentIntentCommand command) {
		return new PaymentIntent(command.orderId(), command.userId(), command.customerEmail(), command.amount(),
				command.idempotencyKey());
	}

	public void markSucceeded(String providerReference) {
		requirePending();
		this.status = PaymentStatus.SUCCEEDED;
		this.providerReference = providerReference;
	}

	public void markFailed(String reason) {
		requirePending();
		this.status = PaymentStatus.FAILED;
		this.failureReason = reason;
	}

	public void cancel() {
		requirePending();
		this.status = PaymentStatus.CANCELLED;
		this.failureReason = "Cancelled by the customer";
	}

	private void requirePending() {
		if (status.isFinal()) {
			throw new ApiException.Conflict("Payment %s is already in terminal state %s".formatted(id, status));
		}
	}

}
