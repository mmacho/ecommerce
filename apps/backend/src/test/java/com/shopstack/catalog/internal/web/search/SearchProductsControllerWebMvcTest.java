package com.shopstack.catalog.internal.web.search;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.catalog.internal.application.search.SearchProductsQueryHandler;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SearchProductsController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "app.jpa.auditing.enabled=false")
@Import(GlobalExceptionHandler.class)
@DisplayName("Search Products Controller Web Mvc")
class SearchProductsControllerWebMvcTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SearchProductsQueryHandler handler;

	@Test
	void list_returnsPage() throws Exception {
		when(handler.handle(any())).thenReturn(new PageImpl<>(List.of(new ProductResponse(PRODUCT_ID, "K1", "k1",
				"desc", new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L))));

		mockMvc.perform(get("/api/products"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[0].name").value("K1"));
	}

	@Test
	void list_withFields_projectsItems() throws Exception {
		when(handler.handle(any())).thenReturn(new PageImpl<>(List.of(new ProductResponse(PRODUCT_ID, "K1", "k1",
				"desc", new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L))));

		mockMvc.perform(get("/api/products").param("fields", "id,name"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[0].name").value("K1"))
			.andExpect(jsonPath("$.content[0].slug").doesNotExist());
	}

}
