package com.shopstack.notifications.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "order_id")
  private UUID orderId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private NotificationType type;

  @Column(nullable = false, length = 200)
  private String subject;

  @Column(nullable = false, length = 1000)
  private String body;

  @Column(nullable = false)
  private boolean read;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Notification() {
    // JPA
  }

  public Notification(
      UUID userId, UUID orderId, NotificationType type, String subject, String body) {
    this.id = UUID.randomUUID();
    this.userId = userId;
    this.orderId = orderId;
    this.type = type;
    this.subject = subject;
    this.body = body;
    this.read = false;
  }

  @PrePersist
  void onCreate() {
    this.createdAt = Instant.now();
  }

  public void markRead() {
    this.read = true;
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public UUID getOrderId() {
    return orderId;
  }

  public NotificationType getType() {
    return type;
  }

  public String getSubject() {
    return subject;
  }

  public String getBody() {
    return body;
  }

  public boolean isRead() {
    return read;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
