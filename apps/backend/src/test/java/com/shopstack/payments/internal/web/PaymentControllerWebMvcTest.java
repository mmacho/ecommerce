package com.shopstack.payments.internal.web;

import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.payments.internal.application.get.GetPaymentIntentQueryHandler;
import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommandHandler;
import com.shopstack.payments.internal.application.webhook.HandleWebhookCommandHandler;
import com.shopstack.payments.internal.web.get.GetPaymentIntentController;
import com.shopstack.payments.internal.web.simulate.SimulatePaymentController;
import com.shopstack.payments.internal.web.webhook.HandlePaymentWebhookController;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.Objects;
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
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({ GetPaymentIntentController.class, SimulatePaymentController.class, HandlePaymentWebhookController.class })
@AutoConfigureMockMvc(addFilters = false)
@Import({ GlobalExceptionHandler.class, PaymentControllerWebMvcTest.Mocks.class,
		PaymentControllerWebMvcTest.SecurityArgResolverConfig.class })
@DisplayName("Payment Controller Web Mvc")
class PaymentControllerWebMvcTest {

	private static final UUID PAYMENT_INTENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");

	@Autowired
	private MockMvc mockMvc;

	@TestConfiguration
	static class Mocks {

		@Bean
		GetPaymentIntentQueryHandler getIntent() {

			return Mockito.mock(GetPaymentIntentQueryHandler.class);
		}

		@Bean
		SimulatePaymentCommandHandler simulatePayment() {

			return Mockito.mock(SimulatePaymentCommandHandler.class);
		}

		@Bean
		HandleWebhookCommandHandler handleWebhook() {

			return Mockito.mock(HandleWebhookCommandHandler.class);
		}

	}

	@Test
	void simulate_missingCardNumber_returns400ProblemDetail() throws Exception {

		String invalidJson = """
				{"scenario":"APPROVED"}
				""";

		mockMvc
			.perform(post("/api/payments/{id}/simulate", PAYMENT_INTENT_ID).with(userJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void simulate_invalidCardNumberFormat_returns400ProblemDetail() throws Exception {

		String invalidJson = """
				{"cardNumber":"not-a-number","scenario":"APPROVED"}
				""";

		mockMvc
			.perform(post("/api/payments/{id}/simulate", PAYMENT_INTENT_ID).with(userJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void simulate_invalidScenario_returns400ProblemDetail() throws Exception {

		String invalidJson = """
				{"cardNumber":"4242424242424242","scenario":"INVALID"}
				""";

		mockMvc
			.perform(post("/api/payments/{id}/simulate", PAYMENT_INTENT_ID).with(userJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void simulate_missingIfMatch_returns428() throws Exception {

		String body = """
				{"cardNumber":"4242424242424242","scenario":"APPROVED"}
				""";

		mockMvc
			.perform(post("/api/payments/{id}/simulate", PAYMENT_INTENT_ID).with(userJwt())
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isPreconditionRequired())
			.andExpect(jsonPath("$.code").value("precondition-required"));
	}

	@Test
	void simulate_malformedIfMatch_returns400() throws Exception {

		String body = """
				{"cardNumber":"4242424242424242","scenario":"APPROVED"}
				""";

		mockMvc
			.perform(post("/api/payments/{id}/simulate", PAYMENT_INTENT_ID).with(userJwt())
				.header("If-Match", "bad")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("bad-request"));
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

	@TestConfiguration
	static class SecurityArgResolverConfig implements WebMvcConfigurer {

		@Override
		public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {

			resolvers.add(new AuthenticationPrincipalArgumentResolver());
		}

	}

	private static RequestPostProcessor userJwt() {

		return request -> {
			Jwt jwt = Jwt.withTokenValue("test-token")
				.header("alg", "none")
				.subject("00000000-0000-0000-0000-000000000001")
				.build();
			SecurityContextHolder.getContext()
				.setAuthentication(new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject()));
			return request;
		};
	}

}
