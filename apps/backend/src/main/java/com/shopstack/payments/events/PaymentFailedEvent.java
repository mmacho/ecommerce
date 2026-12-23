package com.shopstack.payments.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published for declines and gateway/network errors. {@code reason} is safe to show to the user and
 * is persisted with the order failure.
 */
public record PaymentFailedEvent(
    UUID paymentId,
    UUID orderId,
    UUID userId,
    String customerEmail,
    BigDecimal amount,
    String reason,
    Instant occurredAt) {}
