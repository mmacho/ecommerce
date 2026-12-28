package com.shopstack.catalog.internal.application.update;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.CategoryFinder;
import com.shopstack.catalog.internal.application.find.ProductFinder;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Product updater")
class ProductUpdaterTest {

	@Mock
	private ProductFinder productFinder;

	@Mock
	private CategoryFinder categoryFinder;

	@InjectMocks
	private ProductUpdater updater;

	@Test
	@DisplayName("updates product when version matches")
	void update_matchingVersion_updates() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Product product = mock(Product.class);
		Category category = mock(Category.class);
		when(productFinder.activeById(id)).thenReturn(product);
		when(product.getVersion()).thenReturn(2L);
		when(categoryFinder.bySlug("tech")).thenReturn(category);

		Product result = updater.update(id, 2L, "Name", "Desc", new BigDecimal("9.99"), 5, "tech");

		assertThat(result).isSameAs(product);
		verify(product).updateDetails("Name", "Desc", new BigDecimal("9.99"), 5, category);
	}

	@Test
	@DisplayName("rejects update when version mismatches")
	void update_versionMismatch_throwsPreconditionFailed() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Product product = mock(Product.class);
		when(productFinder.activeById(id)).thenReturn(product);
		when(product.getVersion()).thenReturn(3L);

		assertThatThrownBy(() -> updater.update(id, 2L, "Name", "Desc", new BigDecimal("9.99"), 5, "tech"))
			.isInstanceOf(ApiException.PreconditionFailed.class)
			.hasMessageContaining(id.toString());
	}

}
