package com.shopstack.catalog.internal.application.reservestock;

import com.shopstack.catalog.api.ProductSnapshot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductSnapshotMapper;
import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.support.CategoryMother;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.support.ProductMother;
import com.shopstack.catalog.internal.domain.ProductRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Reserve Stock")
class ReserveStockTest {

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Mock
	private ProductRepository products;

	@Mock
	private ProductFinder productFinder;

	private final ProductSnapshotMapper snapshotMapper = new ProductSnapshotMapper();

	@Test
	void handle_reservesAndFlushes() {

		ReserveStock useCase = new ReserveStock(productFinder, products, snapshotMapper);
		Product product = product();
		when(productFinder.activeById(PRODUCT_ID)).thenReturn(product);

		ProductSnapshot snap = useCase.handle(new ReserveStockCommand(PRODUCT_ID, 2));

		assertThat(snap.name()).isEqualTo("K1");
		assertThat(product.getStock()).isEqualTo(3);
		verify(products).flush();
	}

	private static Product product() {

		return ProductMother.withCategory("k1", CategoryMother.keyboards(), 5);
	}

}
