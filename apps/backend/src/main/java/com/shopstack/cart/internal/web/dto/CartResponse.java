package com.shopstack.cart.internal.web.dto;

import com.shopstack.cart.internal.domain.Cart;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record CartResponse(List<Line> items, int itemCount, BigDecimal total) {

  public CartResponse {
    items = List.copyOf(items);
  }

  public static CartResponse from(Cart cart) {
    return new CartResponse(
        cart.getItems().stream().map(Line::from).toList(),
        cart.getItems().stream().mapToInt(line -> line.getQuantity()).sum(),
        cart.total());
  }

  public record Line(
      UUID productId, String productName, BigDecimal unitPrice, int quantity, BigDecimal subtotal) {
    static Line from(com.shopstack.cart.internal.domain.CartItem item) {
      return new Line(
          item.getProductId(),
          item.getProductName(),
          item.getUnitPrice(),
          item.getQuantity(),
          item.subtotal());
    }
  }
}
