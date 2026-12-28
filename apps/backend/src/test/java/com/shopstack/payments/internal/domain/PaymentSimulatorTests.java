package com.shopstack.payments.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Payment Simulator Tests")
class PaymentSimulatorTests {

	@Test
	void approvesAValidCardByDefault() {
		PaymentOutcome outcome = PaymentSimulator.simulate("4242 4242 4242 4242", null);
		assertThat(outcome).isInstanceOf(PaymentOutcome.Approved.class);
	}

	@Test
	void declinesCardEndingIn0002() {
		PaymentOutcome outcome = PaymentSimulator.simulate("4000000000000002", null);
		assertThat(outcome).isInstanceOfSatisfying(PaymentOutcome.Declined.class,
				declined -> assertThat(declined.reason()).contains("Insufficient funds"));
	}

	@Test
	void explicitScenarioWinsOverCardNumber() {
		PaymentOutcome outcome = PaymentSimulator.simulate("4242424242424242", "TIMEOUT");
		assertThat(outcome).isInstanceOf(PaymentOutcome.GatewayError.class);
	}

	@Test
	void rejectsInvalidLuhn() {
		assertThatThrownBy(() -> PaymentSimulator.simulate("1234567890123456", null))
			.isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	void rejectsUnknownScenario() {
		assertThatThrownBy(() -> PaymentSimulator.simulate("4242424242424242", "EXPLODE"))
			.isInstanceOf(ApiException.BadRequest.class);
	}

}
