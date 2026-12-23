package com.shopstack.payments.internal.service;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentOutcome;
import com.shopstack.payments.internal.domain.PaymentSimulator;
import com.shopstack.payments.internal.domain.PaymentStatus;
import com.shopstack.shared.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PaymentService implements PaymentApi {

  private final PaymentIntentRepository payments;
  private final ApplicationEventPublisher events;
  private final String webhookSecret;

  public PaymentService(
      PaymentIntentRepository payments,
      ApplicationEventPublisher events,
      @Value("${app.payments.webhook-secret}") String webhookSecret) {
    this.payments = payments;
    this.events = events;
    this.webhookSecret = webhookSecret;
  }

  @Override
  @Transactional
  public PaymentIntentView createIntent(CreatePaymentIntentCommand command) {
    if (command.amount().signum() <= 0) {
      throw new ApiException.BadRequest("Payment amount must be positive.");
    }
    // Order-level idempotency guarantees this is called once per order. A unique key still
    // protects against accidental duplicates; a production gateway would do an upsert instead.
    return payments
        .findByIdempotencyKey(command.idempotencyKey())
        .map(PaymentService::view)
        .orElseGet(() -> view(payments.save(PaymentIntent.create(command))));
  }

  @Override
  public PaymentIntentView getIntent(UUID paymentIntentId, UUID requesterId, boolean admin) {
    PaymentIntent intent = find(paymentIntentId);
    if (!admin && !intent.getUserId().equals(requesterId)) {
      throw new ApiException.Forbidden("You cannot inspect another user's payment.");
    }
    return view(intent);
  }

  @Override
  @Transactional
  public void cancelIntent(UUID paymentIntentId) {
    payments
        .findById(paymentIntentId)
        .filter(intent -> intent.getStatus() == PaymentStatus.PENDING)
        .ifPresent(PaymentIntent::cancel);
  }

  /** Deterministic sandbox: the caller (or the card number) selects the outcome. */
  @Transactional
  public PaymentIntentView simulate(
      UUID paymentIntentId, UUID requesterId, boolean admin, String cardNumber, String scenario) {
    PaymentIntent intent = find(paymentIntentId);
    if (!admin && !intent.getUserId().equals(requesterId)) {
      throw new ApiException.Forbidden("You cannot operate another user's payment.");
    }
    return applyOutcome(intent, PaymentSimulator.simulate(cardNumber, scenario));
  }

  /**
   * Simulated provider callback. It is unauthenticated at the HTTP layer but requires the shared
   * webhook secret (compared in constant time). A real gateway would verify a signature.
   */
  @Transactional
  public PaymentIntentView handleWebhook(
      String providedSecret, UUID paymentIntentId, String status, String reason) {
    if (!constantTimeEquals(providedSecret, webhookSecret)) {
      throw new ApiException.Forbidden("Invalid webhook secret.");
    }
    PaymentIntent intent = find(paymentIntentId);
    PaymentOutcome outcome =
        "SUCCEEDED".equalsIgnoreCase(status)
            ? new PaymentOutcome.Approved("WEBHOOK")
            : new PaymentOutcome.Declined(
                reason == null || reason.isBlank() ? "Webhook reported a failure" : reason);
    return applyOutcome(intent, outcome);
  }

  private PaymentIntentView applyOutcome(PaymentIntent intent, PaymentOutcome outcome) {
    if (intent.getStatus().isFinal()) {
      // Idempotent callback: duplicates (retries, double clicks) must not re-publish events.
      return view(intent);
    }
    switch (outcome) {
      case PaymentOutcome.Approved approved -> {
        intent.markSucceeded(approved.providerReference());
        events.publishEvent(
            new PaymentSucceededEvent(
                intent.getId(),
                intent.getOrderId(),
                intent.getUserId(),
                intent.getCustomerEmail(),
                intent.getAmount(),
                Instant.now()));
      }
      case PaymentOutcome.Declined declined -> fail(intent, declined.reason());
      case PaymentOutcome.GatewayError error -> fail(intent, "GATEWAY_ERROR: " + error.reason());
    }
    return view(intent);
  }

  private void fail(PaymentIntent intent, String reason) {
    intent.markFailed(reason);
    events.publishEvent(
        new PaymentFailedEvent(
            intent.getId(),
            intent.getOrderId(),
            intent.getUserId(),
            intent.getCustomerEmail(),
            intent.getAmount(),
            reason,
            Instant.now()));
  }

  private PaymentIntent find(UUID paymentIntentId) {
    return payments
        .findById(paymentIntentId)
        .orElseThrow(
            () -> new ApiException.NotFound("Payment %s not found".formatted(paymentIntentId)));
  }

  private static boolean constantTimeEquals(String provided, String expected) {
    if (provided == null) {
      return false;
    }
    return MessageDigest.isEqual(
        provided.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
  }

  private static PaymentIntentView view(PaymentIntent intent) {
    return new PaymentIntentView(
        intent.getId(),
        intent.getOrderId(),
        intent.getStatus().name(),
        intent.getAmount(),
        intent.getCurrency(),
        intent.getFailureReason(),
        intent.getCreatedAt());
  }
}
