package com.shopstack.payments.internal.web.webhook;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.payments.internal.application.webhook.HandleWebhookCommandHandler;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HandlePaymentWebhookController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({ GlobalExceptionHandler.class, HandlePaymentWebhookControllerWebMvcTest.Mocks.class })
@DisplayName("Handle Payment Webhook Controller Web Mvc")
class HandlePaymentWebhookControllerWebMvcTest {

	private static final UUID PAYMENT_INTENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");

	@Autowired
	private MockMvc mockMvc;

	@TestConfiguration
	static class Mocks {

		@Bean
		HandleWebhookCommandHandler handleWebhook() {
			return Mockito.mock(HandleWebhookCommandHandler.class);
		}

	}

	@Test
	void webhook_missingSecretHeader_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"paymentIntentId":"%s","status":"SUCCEEDED","reason":""}
				""".formatted(PAYMENT_INTENT_ID);

		mockMvc.perform(post("/api/payments/webhook").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("missing-request-header"));
	}

}
