package com.shopstack.cart.internal.web.changequantity;

import jakarta.validation.constraints.Min;

public record UpdateCartItemRequest(@Min(0) int quantity) {
}
