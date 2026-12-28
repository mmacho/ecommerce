package com.shopstack.cart.internal.web.additem;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.cart.internal.application.additem.AddCartItemCommandHandler;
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

@WebMvcTest(AddCartItemController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("Add Cart Item Controller Web Mvc")
class AddCartItemControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AddCartItemCommandHandler addItem;

	@Test
	void add_missingProductId_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"productId":null,"quantity":1}
				""";
		mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@Test
	void add_zeroQuantity_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"productId":"%s","quantity":0}
				""".formatted(PRODUCT_ID);
		mockMvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

}
