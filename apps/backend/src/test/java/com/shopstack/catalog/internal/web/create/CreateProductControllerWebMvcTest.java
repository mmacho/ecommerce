package com.shopstack.catalog.internal.web.create;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.catalog.internal.application.create.CreateProductCommandHandler;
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

@WebMvcTest(CreateProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "app.jpa.auditing.enabled=false")
@Import(GlobalExceptionHandler.class)
@DisplayName("Create Product Controller Web Mvc")
class CreateProductControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreateProductCommandHandler handler;

	@Test
	void create_validRequest_returns201WithLocation() throws Exception {
		when(handler.handle(any())).thenReturn(new ProductResponse(PRODUCT_ID, "K1", "k1", "desc",
				new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L));

		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"K1","slug":"k1","description":"desc","price":10.00,"stock":5,"categorySlug":"keyboards"}
				"""))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", "/api/products/" + PRODUCT_ID))
			.andExpect(jsonPath("$.name").value("K1"));
	}

	@Test
	void create_invalidBody_returns400ProblemDetail() throws Exception {
		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("""
				{"name":"","slug":"","description":"","price":0,"stock":-1,"categorySlug":""}
				""")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("validation-failed"));
	}

}
