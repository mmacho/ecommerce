package com.shopstack.payments;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.create.CreatePaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommand;
import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommandHandler;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@TestPropertySource(properties = "app.payments.webhook-secret=test-secret")
@DisplayName("Payment Simulation Module IT")
class PaymentSimulationModuleIT {

	@Autowired
	CreatePaymentIntentCommandHandler createIntent;

	@Autowired
	SimulatePaymentCommandHandler simulatePayment;

	@Test
	void approvesPaymentWithValidCard() {
		UUID userId = UUID.randomUUID();
		PaymentApi.PaymentIntentView created = createIntent.handle(new PaymentApi.CreatePaymentIntentCommand(
				UUID.randomUUID(), userId, "user@test.dev", new BigDecimal("25.00"), "idem-" + UUID.randomUUID()));

		PaymentApi.PaymentIntentView result = simulatePayment.handle(new SimulatePaymentCommand(created.id(),
				created.version(), userId, false, "4111111111111111", "APPROVED"));

		assertThat(result.status()).isEqualTo("SUCCEEDED");
		assertThat(result.failureReason()).isNull();
	}

}
