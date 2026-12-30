package com.shopstack.orders.internal.web;

import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.orders.internal.application.cancelorder.CancelOrderCommandHandler;
import com.shopstack.orders.internal.application.getorder.GetOrderQueryHandler;
import com.shopstack.orders.internal.application.listorders.ListOrdersQueryHandler;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.orders.internal.web.cancel.CancelOrderController;
import com.shopstack.orders.internal.web.get.GetOrderController;
import com.shopstack.orders.internal.web.list.ListOrdersController;
import com.shopstack.orders.internal.web.place.PlaceOrderController;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({ PlaceOrderController.class, CancelOrderController.class, GetOrderController.class,
		ListOrdersController.class })
@AutoConfigureMockMvc(addFilters = false)
@Import({ GlobalExceptionHandler.class, OrderControllerWebMvcTest.SecurityArgResolverConfig.class })
@DisplayName("Order Controller Web Mvc")
class OrderControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-000000000020");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlaceOrderCommandHandler placeOrder;

	@MockitoBean
	private CancelOrderCommandHandler cancelOrder;

	@MockitoBean
	private GetOrderQueryHandler getOrder;

	@MockitoBean
	private ListOrdersQueryHandler listOrders;

	@Test
	void create_emptyItems_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"items":[]}
				""";

		mockMvc
			.perform(post("/api/orders").header("Idempotency-Key", "idem-1")
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void create_nullItems_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"items":null}
				""";

		mockMvc
			.perform(post("/api/orders").header("Idempotency-Key", "idem-2")
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest());
	}

	@Test
	void create_missingProductId_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"items":[{"productId":null,"quantity":1}]}
				""";

		mockMvc
			.perform(post("/api/orders").header("Idempotency-Key", "idem-3")
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void create_invalidQuantityZero_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"items":[{"productId":"%s","quantity":0}]}
				""".formatted(PRODUCT_ID);

		mockMvc
			.perform(post("/api/orders").header("Idempotency-Key", "idem-4")
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void create_negativeQuantity_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"items":[{"productId":"%s","quantity":-1}]}
				""".formatted(PRODUCT_ID);

		mockMvc
			.perform(post("/api/orders").header("Idempotency-Key", "idem-5")
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void cancel_missingIfMatch_returns428() throws Exception {
		mockMvc.perform(post("/api/orders/{id}/cancel", ORDER_ID).with(userJwt()))
			.andExpect(status().isPreconditionRequired())
			.andExpect(jsonPath("$.code").value("precondition-required"));
	}

	@Test
	void cancel_malformedIfMatch_returns400() throws Exception {
		mockMvc.perform(post("/api/orders/{id}/cancel", ORDER_ID).with(userJwt()).header("If-Match", "bad"))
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
