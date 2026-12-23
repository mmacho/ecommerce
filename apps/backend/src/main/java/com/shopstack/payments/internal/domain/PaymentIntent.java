package com.shopstack.payments.internal.domain;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_intents")
public class PaymentIntent {

  @Id private UUID id;

  @Column(name = "order_id", nullable = false)
  private UUID orderId;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "customer_email", nullable = false, length = 200)
  private String customerEmail;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private PaymentStatus status;

  @Column(name = "provider_reference", length = 120)
  private String providerReference;

  @Column(name = "failure_reason", length = 300)
  private String failureReason;

  @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
  private String idempotencyKey;

  @Version private long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected PaymentIntent() {
    // JPA
  }

  private PaymentIntent(
      UUID orderId, UUID userId, String customerEmail, BigDecimal amount, String idempotencyKey) {
    this.id = UUID.randomUUID();
    this.orderId = orderId;
    this.userId = userId;
    this.customerEmail = customerEmail;
    this.amount = amount;
    this.currency = "EUR";
    this.status = PaymentStatus.PENDING;
    this.idempotencyKey = idempotencyKey;
  }

  public static PaymentIntent create(PaymentApi.CreatePaymentIntentCommand command) {
    return new PaymentIntent(
        command.orderId(),
        command.userId(),
        command.customerEmail(),
        command.amount(),
        command.idempotencyKey());
  }

  @PrePersist
  void onCreate() {
    Instant now = Instant.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = Instant.now();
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
      throw new ApiException.Conflict(
          "Payment %s is already in terminal state %s".formatted(id, status));
    }
  }

  public UUID getId() {
    return id;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getCustomerEmail() {
    return customerEmail;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public PaymentStatus getStatus() {
    return status;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
