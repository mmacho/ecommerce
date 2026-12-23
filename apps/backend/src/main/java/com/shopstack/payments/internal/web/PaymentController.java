package com.shopstack.payments.internal.web;

import com.shopstack.payments.internal.service.PaymentService;
import com.shopstack.payments.internal.web.dto.PaymentResponse;
import com.shopstack.payments.internal.web.dto.SimulatePaymentRequest;
import com.shopstack.payments.internal.web.dto.WebhookRequest;
import com.shopstack.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
class PaymentController {

  private final PaymentService payments;

  PaymentController(PaymentService payments) {
    this.payments = payments;
  }

  @GetMapping("/{paymentIntentId}")
  PaymentResponse get(@PathVariable UUID paymentIntentId, @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    return PaymentResponse.from(payments.getIntent(paymentIntentId, user.id(), user.isAdmin()));
  }

  /** Sandbox endpoint: the checkout simulator calls it with an explicit scenario. */
  @PostMapping("/{paymentIntentId}/simulate")
  PaymentResponse simulate(
      @PathVariable UUID paymentIntentId,
      @Valid @RequestBody SimulatePaymentRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    return PaymentResponse.from(
        payments.simulate(
            paymentIntentId, user.id(), user.isAdmin(), request.cardNumber(), request.scenario()));
  }

  /** Provider callback simulation; guarded by the shared webhook secret, not by a user JWT. */
  @PostMapping("/webhook")
  PaymentResponse webhook(
      @RequestHeader("X-Webhook-Secret") String secret,
      @Valid @RequestBody WebhookRequest request) {
    return PaymentResponse.from(
        payments.handleWebhook(
            secret, request.paymentIntentId(), request.status(), request.reason()));
  }
}
