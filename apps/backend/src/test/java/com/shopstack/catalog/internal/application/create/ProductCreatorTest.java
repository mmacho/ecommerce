package com.shopstack.catalog.internal.application.create;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.CategoryFinder;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Product Creator")
class ProductCreatorTest {

	@Mock
	private ProductRepository products;

	@Mock
	private CategoryFinder categoryFinder;

	@InjectMocks
	private ProductCreator creator;

	@Test
	void create_savesProductWhenSlugIsFree() {
		Category category = mock(Category.class);
		when(products.existsBySlug("k1")).thenReturn(false);
		when(categoryFinder.bySlug("keyboards")).thenReturn(category);
		when(products.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

		Product product = creator.create("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards");

		assertThat(product.getName()).isEqualTo("K1");
		assertThat(product.getCategory()).isSameAs(category);
		verify(products).save(any(Product.class));
	}

	@Test
	void create_rejectsDuplicateSlug() {
		when(products.existsBySlug("k1")).thenReturn(true);

		assertThatThrownBy(() -> creator.create("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards"))
			.isInstanceOf(ApiException.Conflict.class);
	}

}
