package com.shopstack.payments.internal.application.webhook;

import com.shopstack.payments.api.PaymentApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class HandleWebhookCommandHandler {

	private final PaymentWebhookProcessor useCase;

	public PaymentApi.PaymentIntentView handle(@Valid HandleWebhookCommand command) {
		return useCase.handle(command);
	}

}
