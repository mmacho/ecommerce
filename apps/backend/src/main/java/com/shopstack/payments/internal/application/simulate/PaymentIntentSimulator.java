package com.shopstack.payments.internal.application.simulate;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.PaymentOutcomeApplier;
import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentSimulator;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentIntentSimulator {

	private final PaymentIntentRepository repository;

	private final PaymentOutcomeApplier outcomes;

	@Transactional
	public PaymentApi.PaymentIntentView handle(SimulatePaymentCommand command) {
		PaymentIntent intent = repository.findById(command.paymentIntentId())
			.orElseThrow(() -> new ApiException.NotFound("Payment %s not found".formatted(command.paymentIntentId())));
		if (!command.admin() && !intent.getUserId().equals(command.userId())) {
			// 404 (not 403) to avoid confirming resource existence (BOLA/oracle
			// hardening).
			throw new ApiException.NotFound("Payment %s not found".formatted(command.paymentIntentId()));
		}
		if (!command.expectedVersion().equals(intent.getVersion())) {
			throw new ApiException.PreconditionFailed("Payment %s version mismatch. Refresh the resource and retry."
				.formatted(command.paymentIntentId()));
		}
		return outcomes.apply(intent, PaymentSimulator.simulate(command.cardNumber(), command.scenario()));
	}

}
