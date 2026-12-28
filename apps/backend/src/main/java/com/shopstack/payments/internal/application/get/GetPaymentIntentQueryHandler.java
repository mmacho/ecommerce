package com.shopstack.payments.internal.application.get;

import com.shopstack.payments.api.PaymentApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class GetPaymentIntentQueryHandler {

	private final PaymentIntentReader useCase;

	public PaymentApi.PaymentIntentView handle(@Valid GetPaymentIntentQuery query) {
		return useCase.handle(query);
	}

}
