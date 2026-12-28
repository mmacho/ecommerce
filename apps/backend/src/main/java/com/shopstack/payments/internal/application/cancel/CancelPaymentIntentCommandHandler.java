package com.shopstack.payments.internal.application.cancel;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CancelPaymentIntentCommandHandler {

	private final PaymentIntentCanceller useCase;

	public void handle(@Valid CancelPaymentIntentCommand command) {
		useCase.handle(command);
	}

}
