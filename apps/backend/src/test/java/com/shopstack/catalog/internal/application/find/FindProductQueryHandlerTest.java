package com.shopstack.catalog.internal.application.find;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.domain.Product;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Find product query handler")
class FindProductQueryHandlerTest {

	@Mock
	private ProductFinder productFinder;

	@Mock
	private ProductResponseMapper mapper;

	@InjectMocks
	private FindProductQueryHandler handler;

	@Test
	@DisplayName("finds active product and maps response")
	void handle_findsAndMaps() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Product product = mock(Product.class);
		ProductResponse response = new ProductResponse(id, "P", "p", "d", new BigDecimal("1.00"), 1, "c", "C", true,
				0L);
		when(productFinder.activeById(id)).thenReturn(product);
		when(mapper.toResponse(product)).thenReturn(response);

		ProductResponse result = handler.handle(new FindProductQuery(id));

		assertThat(result).isSameAs(response);
		verify(productFinder).activeById(id);
		verify(mapper).toResponse(product);
	}

}
