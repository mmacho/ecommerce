package com.shopstack.payments.internal.web.dto;

import com.shopstack.payments.api.PaymentApi;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
    UUID id,
    UUID orderId,
    String status,
    BigDecimal amount,
    String currency,
    String failureReason,
    Instant createdAt) {

  public static PaymentResponse from(PaymentApi.PaymentIntentView view) {
    return new PaymentResponse(
        view.id(),
        view.orderId(),
        view.status(),
        view.amount(),
        view.currency(),
        view.failureReason(),
        view.createdAt());
  }
}
