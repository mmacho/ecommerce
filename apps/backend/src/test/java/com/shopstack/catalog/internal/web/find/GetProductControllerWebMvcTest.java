package com.shopstack.catalog.internal.web.find;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GetProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "app.jpa.auditing.enabled=false")
@Import(GlobalExceptionHandler.class)
@DisplayName("Get Product Controller Web Mvc")
class GetProductControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FindProductQueryHandler handler;

	@Test
	void get_returnsProduct() throws Exception {
		when(handler.handle(any())).thenReturn(new ProductResponse(PRODUCT_ID, "K1", "k1", "desc",
				new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L));

		mockMvc.perform(get("/api/products/{id}", PRODUCT_ID))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("K1"));
	}

	@Test
	void get_withFields_returnsProjectedFields() throws Exception {
		when(handler.handle(any())).thenReturn(new ProductResponse(PRODUCT_ID, "K1", "k1", "desc",
				new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L));

		mockMvc.perform(get("/api/products/{id}", PRODUCT_ID).param("fields", "id,name"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(PRODUCT_ID.toString()))
			.andExpect(jsonPath("$.name").value("K1"))
			.andExpect(jsonPath("$.slug").doesNotExist());
	}

	@Test
	void get_withUnknownField_returns400() throws Exception {
		when(handler.handle(any())).thenReturn(new ProductResponse(PRODUCT_ID, "K1", "k1", "desc",
				new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L));

		mockMvc.perform(get("/api/products/{id}", PRODUCT_ID).param("fields", "id,nope"))
			.andExpect(status().isBadRequest());
	}

}
