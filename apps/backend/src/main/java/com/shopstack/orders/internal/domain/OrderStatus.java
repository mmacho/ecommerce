package com.shopstack.orders.internal.domain;

public enum OrderStatus {
  PENDING_PAYMENT,
  PAID,
  PAYMENT_FAILED,
  CANCELLED
}
