package com.shopstack.catalog.internal.application.find;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Product finder")
class ProductFinderTest {

	@Mock
	private ProductRepository repository;

	@InjectMocks
	private ProductFinder finder;

	@Test
	@DisplayName("returns active product by id")
	void activeById_returnsActiveProduct() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Product product = mock(Product.class);
		when(product.isActive()).thenReturn(true);
		when(repository.findWithCategoryById(id)).thenReturn(Optional.of(product));

		Product result = finder.activeById(id);

		assertThat(result).isSameAs(product);
	}

	@Test
	@DisplayName("rejects inactive product")
	void activeById_rejectsInactive() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Product product = mock(Product.class);
		when(product.isActive()).thenReturn(false);
		when(repository.findWithCategoryById(id)).thenReturn(Optional.of(product));

		assertThatThrownBy(() -> finder.activeById(id)).isInstanceOf(ApiException.NotFound.class)
			.hasMessageContaining(id.toString());
	}

	@Test
	@DisplayName("rejects missing product for active lookup")
	void activeById_rejectsMissing() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000003");
		when(repository.findWithCategoryById(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> finder.activeById(id)).isInstanceOf(ApiException.NotFound.class)
			.hasMessageContaining(id.toString());
	}

	@Test
	@DisplayName("returns product by id regardless of active status")
	void byId_returnsProduct() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000004");
		Product product = mock(Product.class);
		when(repository.findWithCategoryById(id)).thenReturn(Optional.of(product));

		assertThat(finder.byId(id)).isSameAs(product);
	}

	@Test
	@DisplayName("rejects missing product by id")
	void byId_rejectsMissing() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000005");
		when(repository.findWithCategoryById(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> finder.byId(id)).isInstanceOf(ApiException.NotFound.class)
			.hasMessageContaining(id.toString());
	}

}
