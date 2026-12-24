package com.shopstack.orders.internal.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record PlaceOrderRequest(@NotEmpty List<@Valid Item> items) {

  public PlaceOrderRequest {
    items = List.copyOf(items);
  }

  public record Item(@NotNull UUID productId, @Min(1) int quantity) {}
}
