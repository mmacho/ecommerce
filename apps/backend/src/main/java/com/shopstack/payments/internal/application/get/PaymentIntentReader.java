package com.shopstack.payments.internal.application.get;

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
public class PaymentIntentReader {

	private final PaymentIntentRepository repository;

	@Transactional(readOnly = true)
	public PaymentApi.PaymentIntentView handle(GetPaymentIntentQuery query) {
		PaymentIntent intent = repository.findById(query.paymentIntentId())
			.orElseThrow(() -> new ApiException.NotFound("Payment %s not found".formatted(query.paymentIntentId())));
		if (!query.admin() && !intent.getUserId().equals(query.userId())) {
			// 404 (not 403) to avoid confirming resource existence (BOLA/oracle
			// hardening).
			throw new ApiException.NotFound("Payment %s not found".formatted(query.paymentIntentId()));
		}
		return PaymentViews.from(intent);
	}

}
