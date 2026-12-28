package com.shopstack.catalog.internal.application.releasestock;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.domain.Product;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Release stock")
class ReleaseStockTest {

	@Mock
	private ProductFinder productFinder;

	@InjectMocks
	private ReleaseStock useCase;

	@Test
	@DisplayName("finds product and releases quantity")
	void handle_releasesStock() {
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Product product = mock(Product.class);
		when(productFinder.byId(productId)).thenReturn(product);

		useCase.handle(new ReleaseStockCommand(productId, 3));

		verify(product).release(3);
	}

}
