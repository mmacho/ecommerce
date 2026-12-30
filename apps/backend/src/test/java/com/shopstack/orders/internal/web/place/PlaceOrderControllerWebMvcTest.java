package com.shopstack.orders.internal.web.place;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PlaceOrderController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("Place Order Controller Web Mvc")
class PlaceOrderControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private PlaceOrderCommandHandler placeOrder;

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

}
