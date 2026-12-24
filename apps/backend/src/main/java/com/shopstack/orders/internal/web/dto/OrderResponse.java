package com.shopstack.orders.internal.web.dto;

import com.shopstack.orders.internal.domain.Order;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
    UUID id,
    String status,
    BigDecimal total,
    UUID paymentIntentId,
    String failureReason,
    Instant createdAt,
    List<Line> items) {

  public OrderResponse {
    items = List.copyOf(items);
  }

  public static OrderResponse from(Order order) {
    return new OrderResponse(
        order.getId(),
        order.getStatus().name(),
        order.getTotal(),
        order.getPaymentIntentId(),
        order.getFailureReason(),
        order.getCreatedAt(),
        order.getItems().stream().map(Line::from).toList());
  }

  public record Line(
      UUID productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
    static Line from(com.shopstack.orders.internal.domain.OrderItem item) {
      return new Line(
          item.getProductId(),
          item.getProductName(),
          item.getQuantity(),
          item.getUnitPrice(),
          item.subtotal());
    }
  }
}
