package com.shopstack.payments;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.create.CreatePaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.webhook.HandleWebhookCommand;
import com.shopstack.payments.internal.application.webhook.HandleWebhookCommandHandler;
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
@DisplayName("Payment Webhook Module IT")
class PaymentWebhookModuleIT {

	@Autowired
	CreatePaymentIntentCommandHandler createIntent;

	@Autowired
	HandleWebhookCommandHandler handleWebhook;

	@Test
	void processesSucceededWebhook() {
		UUID userId = UUID.randomUUID();
		PaymentApi.PaymentIntentView created = createIntent.handle(new PaymentApi.CreatePaymentIntentCommand(
				UUID.randomUUID(), userId, "user@test.dev", new BigDecimal("15.00"), "idem-" + UUID.randomUUID()));

		PaymentApi.PaymentIntentView result = handleWebhook
			.handle(new HandleWebhookCommand("test-secret", created.id(), "SUCCEEDED", null));

		assertThat(result.status()).isEqualTo("SUCCEEDED");
	}

	@Test
	void duplicateSucceededWebhookIsIdempotent() {
		UUID userId = UUID.randomUUID();
		PaymentApi.PaymentIntentView created = createIntent.handle(new PaymentApi.CreatePaymentIntentCommand(
				UUID.randomUUID(), userId, "user@test.dev", new BigDecimal("15.00"), "idem-" + UUID.randomUUID()));

		PaymentApi.PaymentIntentView first = handleWebhook
			.handle(new HandleWebhookCommand("test-secret", created.id(), "SUCCEEDED", null));
		PaymentApi.PaymentIntentView second = handleWebhook
			.handle(new HandleWebhookCommand("test-secret", created.id(), "SUCCEEDED", null));

		assertThat(first.status()).isEqualTo("SUCCEEDED");
		assertThat(second.status()).isEqualTo("SUCCEEDED");
		assertThat(second.id()).isEqualTo(first.id());
	}

}
