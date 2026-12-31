package com.shopstack.payments.internal.web.simulate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.payments.internal.application.simulate.SimulatePaymentCommandHandler;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.List;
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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@WebMvcTest(SimulatePaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({ GlobalExceptionHandler.class, SimulatePaymentControllerWebMvcTest.Mocks.class,
		SimulatePaymentControllerWebMvcTest.SecurityArgResolverConfig.class })
@DisplayName("Simulate Payment Controller Web Mvc")
class SimulatePaymentControllerWebMvcTest {

	private static final UUID PAYMENT_INTENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");

	@Autowired
	private MockMvc mockMvc;

	@TestConfiguration
	static class Mocks {

		@Bean
		SimulatePaymentCommandHandler simulatePayment() {
			return Mockito.mock(SimulatePaymentCommandHandler.class);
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
