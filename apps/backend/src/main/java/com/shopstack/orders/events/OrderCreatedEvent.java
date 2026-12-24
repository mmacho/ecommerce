package com.shopstack.orders.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published when an order has been persisted and a payment intent exists.
 *
 * <p>Self-contained on purpose: consumers (notifications) must not query the orders module to do
 * their job. This also makes the event serializable into the outbox table.
 */
public record OrderCreatedEvent(
    UUID orderId,
    UUID userId,
    String customerEmail,
    BigDecimal total,
    List<Line> lines,
    Instant occurredAt) {

  public OrderCreatedEvent {
    lines = List.copyOf(lines);
  }

  public record Line(UUID productId, String productName, int quantity, BigDecimal unitPrice) {}
}
