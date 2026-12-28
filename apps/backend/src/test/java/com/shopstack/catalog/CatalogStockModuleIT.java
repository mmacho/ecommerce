package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.catalog.internal.application.create.CreateProductCommand;
import com.shopstack.catalog.internal.application.create.CreateProductCommandHandler;
import com.shopstack.catalog.internal.application.releasestock.ReleaseStockCommand;
import com.shopstack.catalog.internal.application.releasestock.ReleaseStockCommandHandler;
import com.shopstack.catalog.internal.application.reservestock.ReserveStockCommand;
import com.shopstack.catalog.internal.application.reservestock.ReserveStockCommandHandler;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Catalog Stock Module IT")
class CatalogStockModuleIT {

	@Autowired
	CreateProductCommandHandler createProduct;

	@Autowired
	ReserveStockCommandHandler reserveStock;

	@Autowired
	ReleaseStockCommandHandler releaseStock;

	@Test
	void reservesAndReleasesStock() {
		UUID productId = createProduct
			.handle(new CreateProductCommand("Stock Keyboard", "stock-keyboard", "For stock test",
					new BigDecimal("50.00"), 5, "audio"))
			.id();

		ProductSnapshot reserved = reserveStock.handle(new ReserveStockCommand(productId, 2));

		assertThat(reserved.id()).isEqualTo(productId);
		assertThat(reserved.availableStock()).isEqualTo(3);

		releaseStock.handle(new ReleaseStockCommand(productId, 1));

		ProductSnapshot afterRelease = reserveStock.handle(new ReserveStockCommand(productId, 4));
		assertThat(afterRelease.availableStock()).isZero();
	}

	@Test
	void rejectsReserveWhenInsufficientStock() {
		UUID productId = createProduct
			.handle(new CreateProductCommand("Low Stock Mouse", "low-stock-mouse", "For stock test",
					new BigDecimal("10.00"), 1, "audio"))
			.id();

		assertThatThrownBy(() -> reserveStock.handle(new ReserveStockCommand(productId, 2)))
			.isInstanceOf(ApiException.Conflict.class);
	}

}
