package com.shopstack.payments.internal.domain;

/**
 * Outcome of a (simulated) gateway call.
 *
 * <p>
 * Sealed on purpose: the payment service switches over it exhaustively and the compiler
 * forces us to handle any future outcome before shipping.
 */
public sealed interface PaymentOutcome
		permits PaymentOutcome.Approved, PaymentOutcome.Declined, PaymentOutcome.GatewayError {

	record Approved(String providerReference) implements PaymentOutcome {
	}

	record Declined(String reason) implements PaymentOutcome {
	}

	record GatewayError(String reason) implements PaymentOutcome {
	}

}
