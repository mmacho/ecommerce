package com.shopstack.payments.internal.application;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.domain.PaymentIntent;

public final class PaymentViews {

	private PaymentViews() {
	}

	public static PaymentApi.PaymentIntentView from(PaymentIntent intent) {
		return new PaymentApi.PaymentIntentView(intent.getId(), intent.getOrderId(), intent.getStatus().name(),
				intent.getAmount(), intent.getCurrency(), intent.getFailureReason(), intent.getCreatedAt(),
				intent.getVersion() == null ? 0L : intent.getVersion());
	}

}