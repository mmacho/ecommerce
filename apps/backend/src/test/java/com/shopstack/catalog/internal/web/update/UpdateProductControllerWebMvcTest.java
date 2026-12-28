package com.shopstack.catalog.internal.web.update;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.catalog.internal.application.update.UpdateProductCommandHandler;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UpdateProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "app.jpa.auditing.enabled=false")
@Import(GlobalExceptionHandler.class)
@DisplayName("Update Product Controller Web Mvc")
class UpdateProductControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UpdateProductCommandHandler handler;

	@Test
	void update_valid_returns200() throws Exception {
		when(handler.handle(any())).thenReturn(new ProductResponse(PRODUCT_ID, "K2", "k1", "d2",
				new BigDecimal("12.00"), 7, "keyboards", "Keyboards", true, 0L));

		mockMvc
			.perform(put("/api/products/{id}", PRODUCT_ID).header("If-Match", "\"0\"")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"K2","description":"d2","price":12.00,"stock":7,"categorySlug":"keyboards"}
						"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("K2"));
	}

	@Test
	void update_missingIfMatch_returns428() throws Exception {
		mockMvc.perform(put("/api/products/{id}", PRODUCT_ID).contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"K2","description":"d2","price":12.00,"stock":7,"categorySlug":"keyboards"}
				"""))
			.andExpect(status().isPreconditionRequired())
			.andExpect(jsonPath("$.code").value("precondition-required"));
	}

	@Test
	void update_malformedIfMatch_returns400() throws Exception {
		mockMvc
			.perform(put("/api/products/{id}", PRODUCT_ID).header("If-Match", "abc")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"K2","description":"d2","price":12.00,"stock":7,"categorySlug":"keyboards"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("bad-request"));
	}

}
