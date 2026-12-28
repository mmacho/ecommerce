package com.shopstack.payments.internal.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.payments.api.PaymentApi;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Payment response")
class PaymentResponseTest {

	@Test
	@DisplayName("maps payment intent view to response")
	void from_mapsView() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000010");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000020");
		Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
		PaymentApi.PaymentIntentView view = new PaymentApi.PaymentIntentView(id, orderId, "PENDING",
				new BigDecimal("99.90"), "EUR", null, createdAt, 3L);

		PaymentResponse response = PaymentResponse.from(view);

		assertThat(response.id()).isEqualTo(id);
		assertThat(response.orderId()).isEqualTo(orderId);
		assertThat(response.status()).isEqualTo("PENDING");
		assertThat(response.amount()).isEqualByComparingTo("99.90");
		assertThat(response.currency()).isEqualTo("EUR");
		assertThat(response.failureReason()).isNull();
		assertThat(response.createdAt()).isEqualTo(createdAt);
		assertThat(response.version()).isEqualTo(3L);
	}

}
