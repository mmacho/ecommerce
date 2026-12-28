package com.shopstack.payments;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.internal.application.create.CreatePaymentIntentCommandHandler;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQuery;
import com.shopstack.payments.internal.application.get.GetPaymentIntentQueryHandler;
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
@DisplayName("Payment Intent Module IT")
class PaymentIntentModuleIT {

	@Autowired
	CreatePaymentIntentCommandHandler createIntent;

	@Autowired
	GetPaymentIntentQueryHandler getIntent;

	@Test
	void createsAndReadsIntent() {
		UUID orderId = UUID.randomUUID();
		UUID userId = UUID.randomUUID();

		PaymentApi.PaymentIntentView created = createIntent.handle(new PaymentApi.CreatePaymentIntentCommand(orderId,
				userId, "user@test.dev", new BigDecimal("10.00"), "idem-" + UUID.randomUUID()));

		assertThat(created.status()).isEqualTo("PENDING");
		assertThat(created.orderId()).isEqualTo(orderId);

		PaymentApi.PaymentIntentView loaded = getIntent.handle(new GetPaymentIntentQuery(created.id(), userId, false));

		assertThat(loaded.id()).isEqualTo(created.id());
		assertThat(loaded.amount()).isEqualByComparingTo("10.00");
	}

}
