package com.shopstack.payments.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Public API of the payments module. Orders only depends on this contract. */
public interface PaymentApi {

  PaymentIntentView createIntent(CreatePaymentIntentCommand command);

  PaymentIntentView getIntent(UUID paymentIntentId, UUID requesterId, boolean requesterIsAdmin);

  void cancelIntent(UUID paymentIntentId);

  record CreatePaymentIntentCommand(
      UUID orderId, UUID userId, String customerEmail, BigDecimal amount, String idempotencyKey) {}

  record PaymentIntentView(
      UUID id,
      UUID orderId,
      String status,
      BigDecimal amount,
      String currency,
      String failureReason,
      Instant createdAt) {}
}
