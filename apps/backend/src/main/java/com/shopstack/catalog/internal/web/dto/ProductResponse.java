package com.shopstack.catalog.internal.web.dto;

import com.shopstack.catalog.internal.domain.Product;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(
    UUID id,
    String name,
    String slug,
    String description,
    BigDecimal price,
    int stock,
    String categorySlug,
    String categoryName,
    boolean active) {

  public static ProductResponse from(Product product) {
    return new ProductResponse(
        product.getId(),
        product.getName(),
        product.getSlug(),
        product.getDescription(),
        product.getPrice(),
        product.getStock(),
        product.getCategory().getSlug(),
        product.getCategory().getName(),
        product.isActive());
  }
}
