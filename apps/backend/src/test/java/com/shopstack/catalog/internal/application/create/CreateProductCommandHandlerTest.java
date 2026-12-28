package com.shopstack.catalog.internal.application.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.application.ProductResponse;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Create Product Command Handler")
class CreateProductCommandHandlerTest {

	@Mock
	private ProductCreator productCreator;

	@Mock
	private ProductResponseMapper mapper;

	@InjectMocks
	private CreateProductCommandHandler handler;

	@Test
	void handle_delegatesToCreatorAndMapsResponse() {

		Product product = mock(Product.class);
		ProductResponse response = new ProductResponse(UUID.fromString("00000000-0000-7000-8000-000000000010"), "K1",
				"k1", "desc", new BigDecimal("10.00"), 5, "keyboards", "Keyboards", true, 0L);
		when(productCreator.create("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards")).thenReturn(product);
		when(mapper.toResponse(product)).thenReturn(response);

		ProductResponse result = handler
			.handle(new CreateProductCommand("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards"));

		assertThat(result.name()).isEqualTo("K1");
	}

}
