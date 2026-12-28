package com.shopstack.payments.internal.application.cancel;

import com.shopstack.payments.internal.domain.PaymentIntent;
import com.shopstack.payments.internal.domain.PaymentIntentRepository;
import com.shopstack.payments.internal.domain.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentIntentCanceller {

	private final PaymentIntentRepository repository;

	@Transactional
	public void handle(CancelPaymentIntentCommand command) {
		repository.findById(command.paymentIntentId())
			.filter(intent -> intent.getStatus() == PaymentStatus.PENDING)
			.ifPresent(PaymentIntent::cancel);
	}

}
