package com.shopstack.orders.internal.domain;

import com.shopstack.shared.error.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "customer_email", nullable = false, length = 200)
  private String customerEmail;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private OrderStatus status;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total;

  @Column(name = "payment_intent_id", unique = true)
  private UUID paymentIntentId;

  @Column(name = "idempotency_key", nullable = false, unique = true, length = 120)
  private String idempotencyKey;

  @Column(name = "failure_reason", length = 300)
  private String failureReason;

  @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<OrderItem> items = new ArrayList<>();

  /** Guards status transitions against concurrent payment callbacks or user cancellation. */
  @Version private long version;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Order() {
    // JPA
  }

  private Order(UUID userId, String customerEmail, String idempotencyKey) {
    this.id = UUID.randomUUID();
    this.userId = userId;
    this.customerEmail = customerEmail;
    this.idempotencyKey = idempotencyKey;
    this.status = OrderStatus.PENDING_PAYMENT;
    this.total = BigDecimal.ZERO;
  }

  public static Order create(UUID userId, String customerEmail, String idempotencyKey) {
    return new Order(userId, customerEmail, idempotencyKey);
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
      throw new ApiException.Conflict(
          "Cannot %s order %s because it is %s".formatted(action, id, status));
    }
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getCustomerEmail() {
    return customerEmail;
  }

  public OrderStatus getStatus() {
    return status;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public UUID getPaymentIntentId() {
    return paymentIntentId;
  }

  public String getIdempotencyKey() {
    return idempotencyKey;
  }

  public String getFailureReason() {
    return failureReason;
  }

  public List<OrderItem> getItems() {
    return Collections.unmodifiableList(items);
  }

  public long getVersion() {
    return version;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
