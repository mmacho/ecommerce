package com.shopstack.payments.internal.domain;

public enum PaymentStatus {
  PENDING,
  SUCCEEDED,
  FAILED,
  CANCELLED;

  public boolean isFinal() {
    return this != PENDING;
  }
}
