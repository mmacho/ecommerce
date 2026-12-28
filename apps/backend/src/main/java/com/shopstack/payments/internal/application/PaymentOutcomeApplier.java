package com.shopstack.payments.internal.application;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentOutcome;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentOutcomeApplier {

	private final ApplicationEventPublisher events;

	public PaymentApi.PaymentIntentView apply(PaymentIntent intent, PaymentOutcome outcome) {
		if (intent.getStatus().isFinal()) {
			return PaymentViews.from(intent);
		}
		switch (outcome) {
			case PaymentOutcome.Approved approved -> {
				intent.markSucceeded(approved.providerReference());
				events.publishEvent(new PaymentSucceededEvent(intent.getId(), intent.getOrderId(), intent.getUserId(),
						intent.getCustomerEmail(), intent.getAmount(), Instant.now()));
			}
			case PaymentOutcome.Declined declined -> fail(intent, declined.reason());
			case PaymentOutcome.GatewayError error -> fail(intent, "GATEWAY_ERROR: " + error.reason());
		}
		return PaymentViews.from(intent);
	}

	private void fail(PaymentIntent intent, String reason) {
		intent.markFailed(reason);
		events.publishEvent(new PaymentFailedEvent(intent.getId(), intent.getOrderId(), intent.getUserId(),
				intent.getCustomerEmail(), intent.getAmount(), reason, Instant.now()));
	}

}
