package com.shopstack.catalog.internal.application.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductFilter;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.domain.Product;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
@DisplayName("Search products query handler")
class SearchProductsQueryHandlerTest {

	@Mock
	private ProductSearcher searcher;

	@Mock
	private ProductResponseMapper mapper;

	@InjectMocks
	private SearchProductsQueryHandler handler;

	@Test
	@DisplayName("delegates search and maps products to responses")
	void handle_delegatesAndMaps() {
		ProductFilter filter = new ProductFilter("lap", "tech", null, null, true);
		Pageable pageable = PageRequest.of(0, 20);
		SearchProductsQuery query = new SearchProductsQuery(filter, pageable);
		Product product = mock(Product.class);
		ProductResponse response = new ProductResponse(UUID.fromString("00000000-0000-0000-0000-000000000001"),
				"Laptop", "laptop", "desc", new BigDecimal("10.00"), 5, "tech", "Tech", true, 0L);
		when(searcher.search(filter, pageable)).thenReturn(new PageImpl<>(List.of(product), pageable, 1));
		when(mapper.toResponse(product)).thenReturn(response);

		Page<ProductResponse> result = handler.handle(query);

		assertThat(result.getContent()).containsExactly(response);
		assertThat(result.getTotalElements()).isEqualTo(1);
		verify(searcher).search(filter, pageable);
		verify(mapper).toResponse(product);
	}

}
