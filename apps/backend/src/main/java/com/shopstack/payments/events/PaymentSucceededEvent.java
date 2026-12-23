package com.shopstack.payments.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Published by payments after a successful capture. Consumed by orders and notifications. */
public record PaymentSucceededEvent(
    UUID paymentId,
    UUID orderId,
    UUID userId,
    String customerEmail,
    BigDecimal amount,
    Instant occurredAt) {}
