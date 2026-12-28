package com.shopstack.payments.internal.application.create;

import com.shopstack.payments.api.PaymentApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CreatePaymentIntentCommandHandler {

	private final PaymentIntentCreator useCase;

	public PaymentApi.PaymentIntentView handle(@Valid PaymentApi.CreatePaymentIntentCommand command) {
		return useCase.handle(command);
	}

}
