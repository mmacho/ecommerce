package com.shopstack.catalog.internal.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
import com.shopstack.catalog.internal.application.search.SearchProductsQueryHandler;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("Catalog Mcp Tools")
class CatalogMcpToolsTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Mock
	private SearchProductsQueryHandler searchProducts;

	@Mock
	private FindProductQueryHandler findProduct;

	@Test
	void searchProducts_returnsReadOnlySummaries() {

		ProductResponse product = productResponse();
		when(searchProducts.handle(any())).thenReturn(new PageImpl<>(List.of(product), PageRequest.of(0, 10), 1));

		CatalogMcpTools tools = new CatalogMcpTools(searchProducts, findProduct);

		List<CatalogMcpTools.ProductSummary> result = tools.searchProducts("clean", "books", 0, 10);

		assertThat(result).hasSize(1);
		CatalogMcpTools.ProductSummary summary = result.getFirst();
		assertThat(summary.name()).isEqualTo("Clean Code");
		assertThat(summary.slug()).isEqualTo("clean-code");
		assertThat(summary.categorySlug()).isEqualTo("books");
		assertThat(summary.price()).isEqualByComparingTo("30.00");
		verify(searchProducts).handle(any());
	}

	@Test
	void getProductDetails_returnsProductSummary() {

		when(findProduct.handle(any())).thenReturn(productResponse());

		CatalogMcpTools tools = new CatalogMcpTools(searchProducts, findProduct);

		CatalogMcpTools.ProductSummary result = tools.getProductDetails(PRODUCT_ID);

		assertThat(result.name()).isEqualTo("Clean Code");
		assertThat(result.slug()).isEqualTo("clean-code");
		assertThat(result.categoryName()).isEqualTo("Books");
		verify(findProduct).handle(any());
	}

	private static ProductResponse productResponse() {

		return new ProductResponse(PRODUCT_ID, "Clean Code", "clean-code", "A handbook", new BigDecimal("30.00"), 5,
				"books", "Books", true, 0L);
	}

}
