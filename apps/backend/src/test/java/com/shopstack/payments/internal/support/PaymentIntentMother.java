package com.shopstack.payments.internal.support;

import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.domain.PaymentIntent;
import java.math.BigDecimal;
import java.util.UUID;

public final class PaymentIntentMother {

	public static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	public static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private PaymentIntentMother() {
	}

	public static PaymentIntent pending(String idempotencyKey) {
		return PaymentIntent.create(new PaymentApi.CreatePaymentIntentCommand(ORDER_ID, USER_ID, "user@test.dev",
				new BigDecimal("10.00"), idempotencyKey));
	}

}
