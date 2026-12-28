package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.internal.application.CategoryResponse;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.catalog.internal.application.create.CreateProductCommand;
import com.shopstack.catalog.internal.application.create.CreateProductCommandHandler;
import com.shopstack.catalog.internal.application.find.FindProductQuery;
import com.shopstack.catalog.internal.application.find.FindProductQueryHandler;
import com.shopstack.catalog.internal.application.listcategories.ListCategoriesQuery;
import com.shopstack.catalog.internal.application.listcategories.ListCategoriesQueryHandler;
import com.shopstack.catalog.internal.application.update.UpdateProductCommand;
import com.shopstack.catalog.internal.application.update.UpdateProductCommandHandler;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Catalog Product Module IT")
class CatalogProductModuleIT {

	@Autowired
	CreateProductCommandHandler createProduct;

	@Autowired
	FindProductQueryHandler findProduct;

	@Autowired
	UpdateProductCommandHandler updateProduct;

	@Autowired
	ListCategoriesQueryHandler listCategories;

	@Test
	void listsSeededCategories() {
		List<CategoryResponse> categories = listCategories.handle(new ListCategoriesQuery());

		assertThat(categories).isNotEmpty();
		assertThat(categories).extracting(CategoryResponse::slug).contains("audio");
	}

	@Test
	void createsFindsAndUpdatesProduct() {
		ProductResponse created = createProduct.handle(new CreateProductCommand("Test Mouse", "test-mouse",
				"Wireless mouse", new BigDecimal("25.00"), 15, "audio"));

		assertThat(created.id()).isNotNull();
		assertThat(created.slug()).isEqualTo("test-mouse");
		assertThat(created.active()).isTrue();

		ProductResponse found = findProduct.handle(new FindProductQuery(created.id()));
		assertThat(found.name()).isEqualTo("Test Mouse");
		assertThat(found.stock()).isEqualTo(15);

		ProductResponse updated = updateProduct.handle(new UpdateProductCommand(created.id(), created.version(),
				"Test Mouse Pro", "Wireless mouse pro", new BigDecimal("29.90"), 20, "audio"));

		assertThat(updated.name()).isEqualTo("Test Mouse Pro");
		assertThat(updated.price()).isEqualByComparingTo("29.90");
		assertThat(updated.stock()).isEqualTo(20);
	}

}
