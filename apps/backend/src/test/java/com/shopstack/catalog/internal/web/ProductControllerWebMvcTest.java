package com.shopstack.catalog.internal.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class ProductControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CatalogService catalog;

	@Test
	void list_returnsProducts() throws Exception {
		Product product = new Product("K1", "k1", "desc", new BigDecimal("10.00"), 5,
				new Category("keyboards", "Keyboards"));
		when(catalog.search(any(), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(product)));

		mockMvc.perform(get("/api/products"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.content[0].name").value("K1"));
	}

	@Test
	void create_invalidBody_returns400ProblemDetail() throws Exception {
		String invalidJson = """
				{"name":"","slug":"","description":"","price":0,"stock":-1,"categorySlug":""}
				""";

		mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

}