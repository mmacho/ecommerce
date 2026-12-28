package com.shopstack.payments.internal.application.webhook;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.PaymentOutcomeApplier;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentOutcome;
import com.shopstack.shared.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import com.shopstack.payments.internal.config.PaymentsProperties;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentWebhookProcessor {

	private final PaymentIntentRepository repository;

	private final PaymentOutcomeApplier outcomes;

	private final String webhookSecret;

	public PaymentWebhookProcessor(PaymentIntentRepository repository, PaymentOutcomeApplier outcomes,
			PaymentsProperties properties) {
		this.repository = repository;
		this.outcomes = outcomes;
		this.webhookSecret = properties.webhookSecret();
	}

	@Transactional
	public PaymentApi.PaymentIntentView handle(HandleWebhookCommand command) {
		if (!constantTimeEquals(command.secret(), webhookSecret)) {
			throw new ApiException.Forbidden("Invalid webhook secret.");
		}
		PaymentIntent intent = repository.findById(command.paymentIntentId())
			.orElseThrow(() -> new ApiException.NotFound("Payment %s not found".formatted(command.paymentIntentId())));
		String reason = command.reason();
		PaymentOutcome outcome = "SUCCEEDED".equalsIgnoreCase(command.status()) ? new PaymentOutcome.Approved("WEBHOOK")
				: new PaymentOutcome.Declined(
						reason == null || reason.isBlank() ? "Webhook reported a failure" : reason);
		return outcomes.apply(intent, outcome);
	}

	private static boolean constantTimeEquals(String provided, String expected) {
		if (provided == null) {
			return false;
		}
		return MessageDigest.isEqual(provided.getBytes(StandardCharsets.UTF_8),
				expected.getBytes(StandardCharsets.UTF_8));
	}

}
