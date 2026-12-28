package com.shopstack.payments.internal.application.simulate;

import com.shopstack.payments.api.PaymentApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class SimulatePaymentCommandHandler {

	private final PaymentIntentSimulator useCase;

	public PaymentApi.PaymentIntentView handle(@Valid SimulatePaymentCommand command) {
		return useCase.handle(command);
	}

}
