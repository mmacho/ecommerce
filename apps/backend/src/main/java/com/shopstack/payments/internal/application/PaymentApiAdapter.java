package com.shopstack.payments.internal.application;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.cancel.CancelPaymentIntentCommand;
import com.shopstack.payments.internal.application.cancel.CancelPaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.create.CreatePaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQuery;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQueryHandler;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentApiAdapter implements PaymentApi {

	private final CreatePaymentIntentCommandHandler createIntent;

	private final GetPaymentIntentQueryHandler getIntent;

	private final CancelPaymentIntentCommandHandler cancelIntent;

	@Override
	public PaymentIntentView createIntent(PaymentApi.CreatePaymentIntentCommand command) {
		return createIntent.handle(command);
	}

	@Override
	public PaymentIntentView getIntent(UUID paymentIntentId, UUID requesterId, boolean admin) {
		return getIntent.handle(new GetPaymentIntentQuery(paymentIntentId, requesterId, admin));
	}

	@Override
	public void cancelIntent(UUID paymentIntentId) {
		cancelIntent.handle(new CancelPaymentIntentCommand(paymentIntentId));
	}

}
