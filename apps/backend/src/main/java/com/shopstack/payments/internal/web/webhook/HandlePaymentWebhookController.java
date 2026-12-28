package com.shopstack.payments.internal.web.webhook;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.payments.internal.application.webhook.HandleWebhookCommand;
import com.shopstack.payments.internal.application.webhook.HandleWebhookCommandHandler;
import com.shopstack.payments.internal.web.dto.PaymentResponse;
import com.shopstack.payments.internal.web.dto.WebhookRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PAYMENTS)
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment operations")
public class HandlePaymentWebhookController {

	private final HandleWebhookCommandHandler handler;

	@PostMapping(ApiPaths.PAYMENT_WEBHOOK)
	@Operation(summary = "Handle payment webhook", description = "Handles payment provider webhook callback.",
			operationId = "handlePaymentWebhook")
	ResponseEntity<PaymentResponse> webhook(@RequestHeader("X-Webhook-Secret") String secret,
			@Valid @RequestBody WebhookRequest request) {
		return ResponseEntity.ok(PaymentResponse.from(handler
			.handle(new HandleWebhookCommand(secret, request.paymentIntentId(), request.status(), request.reason()))));
	}

}
