package com.shopstack.payments.internal.application.create;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.PaymentViews;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentIntentCreator {

	private final PaymentIntentRepository repository;

	@Transactional
	public PaymentApi.PaymentIntentView handle(PaymentApi.CreatePaymentIntentCommand command) {
		if (command.amount().signum() <= 0) {
			throw new ApiException.BadRequest("Payment amount must be positive.");
		}
		return repository.findByIdempotencyKey(command.idempotencyKey())
			.map(PaymentViews::from)
			.orElseGet(() -> PaymentViews.from(repository.save(PaymentIntent.create(command))));
	}

}
