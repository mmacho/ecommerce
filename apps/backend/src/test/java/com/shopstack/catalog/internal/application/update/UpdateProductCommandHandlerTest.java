package com.shopstack.catalog.internal.application.update;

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
@DisplayName("Update product command handler")
class UpdateProductCommandHandlerTest {

	@Mock
	private ProductUpdater productUpdater;

	@Mock
	private ProductResponseMapper mapper;

	@InjectMocks
	private UpdateProductCommandHandler handler;

	@Test
	@DisplayName("delegates update and maps response")
	void handle_delegates() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UpdateProductCommand command = new UpdateProductCommand(id, 2L, "Name", "Desc", new BigDecimal("9.99"), 5,
				"tech");
		Product product = mock(Product.class);
		ProductResponse response = new ProductResponse(id, "Name", "name", "Desc", new BigDecimal("9.99"), 5, "tech",
				"Tech", true, 2L);
		when(productUpdater.update(id, 2L, "Name", "Desc", new BigDecimal("9.99"), 5, "tech")).thenReturn(product);
		when(mapper.toResponse(product)).thenReturn(response);

		ProductResponse result = handler.handle(command);

		assertThat(result).isSameAs(response);
		verify(productUpdater).update(id, 2L, "Name", "Desc", new BigDecimal("9.99"), 5, "tech");
	}

}
