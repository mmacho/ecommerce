package com.shopstack.payments.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class PaymentServiceTest {

  private final PaymentIntentRepository payments = mock(PaymentIntentRepository.class);
  private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
  private final PaymentService service = new PaymentService(payments, events, "secret");

  private PaymentApi.CreatePaymentIntentCommand command(UUID orderId, UUID userId) {
    return new PaymentApi.CreatePaymentIntentCommand(
        orderId, userId, "user@test.dev", new BigDecimal("10.00"), "idem-" + orderId);
  }

  @Test
  void createIntent_rejectsNonPositiveAmount() {
    assertThatThrownBy(() ->
            service.createIntent(
                new PaymentApi.CreatePaymentIntentCommand(
                    UUID.randomUUID(), UUID.randomUUID(), "a@b.com", BigDecimal.ZERO, "k")))
        .isInstanceOf(ApiException.BadRequest.class);
  }

  @Test
  void createIntent_returnsExistingForSameIdempotencyKey() {
    UUID orderId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    PaymentIntent existing = PaymentIntent.create(command(orderId, userId));
    when(payments.findByIdempotencyKey("idem-" + orderId)).thenReturn(Optional.of(existing));
    PaymentApi.PaymentIntentView view = service.createIntent(command(orderId, userId));
    assertThat(view.orderId()).isEqualTo(orderId);
    assertThat(view.status()).isEqualTo("PENDING");
  }

  @Test
  void createIntent_createsNew() {
    UUID orderId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(payments.findByIdempotencyKey("idem-" + orderId)).thenReturn(Optional.empty());
    when(payments.save(any(PaymentIntent.class))).thenAnswer(inv -> inv.getArgument(0));
    PaymentApi.PaymentIntentView view = service.createIntent(command(orderId, userId));
    assertThat(view.amount()).isEqualByComparingTo("10.00");
    verify(payments).save(any(PaymentIntent.class));
  }

  @Test
  void getIntent_forbidsOtherUser() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    assertThatThrownBy(() -> service.getIntent(intent.getId(), UUID.randomUUID(), false))
        .isInstanceOf(ApiException.Forbidden.class);
  }

  @Test
  void getIntent_allowsOwner() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    PaymentApi.PaymentIntentView view = service.getIntent(intent.getId(), owner, false);
    assertThat(view.status()).isEqualTo("PENDING");
  }

  @Test
  void cancelIntent_cancelsPending() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    service.cancelIntent(intent.getId());
    assertThat(intent.getStatus().name()).isEqualTo("CANCELLED");
  }

  @Test
  void simulate_approvesAndPublishesEvent() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    PaymentApi.PaymentIntentView view =
        service.simulate(intent.getId(), owner, false, "4242424242424242", "APPROVED");
    assertThat(view.status()).isEqualTo("SUCCEEDED");
    verify(events).publishEvent(any(PaymentSucceededEvent.class));
  }

  @Test
  void simulate_declinedPublishesFailed() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    PaymentApi.PaymentIntentView view =
        service.simulate(intent.getId(), owner, false, "4242424242424242", "DECLINED");
    assertThat(view.status()).isEqualTo("FAILED");
    verify(events).publishEvent(any(PaymentFailedEvent.class));
  }

  @Test
  void simulate_duplicateIsIdempotent() {
    UUID owner = UUID.randomUUID();
    PaymentIntent intent = PaymentIntent.create(command(UUID.randomUUID(), owner));
    intent.markSucceeded("SIM-4242");
    when(payments.findById(intent.getId())).thenReturn(Optional.of(intent));
    PaymentApi.PaymentIntentView view =
        service.simulate(intent.getId(), owner, false, "4242424242424242", "APPROVED");
    assertThat(view.status()).isEqualTo("SUCCEEDED");
    verify(events, org.mockito.Mockito.never()).publishEvent(any());
  }

  @Test
  void handleWebhook_rejectsBadSecret() {
    assertThatThrownBy(() -> service.handleWebhook("bad", UUID.randomUUID(), "SUCCEEDED", null))
        .isInstanceOf(ApiException.Forbidden.class);
  }

  @Test
  void handleWebhook_successAndFailureAndDefaultReason() {
    UUID owner = UUID.randomUUID();
    PaymentIntent ok = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(ok.getId())).thenReturn(Optional.of(ok));
    PaymentApi.PaymentIntentView success =
        service.handleWebhook("secret", ok.getId(), "SUCCEEDED", null);
    assertThat(success.status()).isEqualTo("SUCCEEDED");

    PaymentIntent fail = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(fail.getId())).thenReturn(Optional.of(fail));
    PaymentApi.PaymentIntentView failed =
        service.handleWebhook("secret", fail.getId(), "FAILED", "nope");
    assertThat(failed.failureReason()).isEqualTo("nope");

    PaymentIntent fail2 = PaymentIntent.create(command(UUID.randomUUID(), owner));
    when(payments.findById(fail2.getId())).thenReturn(Optional.of(fail2));
    PaymentApi.PaymentIntentView failed2 =
        service.handleWebhook("secret", fail2.getId(), "FAILED", " ");
    assertThat(failed2.failureReason()).isEqualTo("Webhook reported a failure");
  }
}
