package com.shopstack.catalog.internal.application.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.application.ProductFilter;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.catalog.internal.domain.ProductSpecifications;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
@DisplayName("Product searcher")
class ProductSearcherTest {

	@Mock
	private ProductRepository repository;

	@InjectMocks
	private ProductSearcher searcher;

	@Test
	@DisplayName("builds active-only spec when filter has no criteria")
	void search_withoutCriteria_usesOnlyActiveSpec() {
		Pageable pageable = PageRequest.of(0, 10);
		Page<Product> expected = new PageImpl<>(List.of());
		Specification<Product> active = specMock();
		Specification<Product> combined = specMock();
		when(repository.findAll(anySpec(), eq(pageable))).thenReturn(expected);

		try (MockedStatic<ProductSpecifications> specs = mockStatic(ProductSpecifications.class)) {
			specs.when(ProductSpecifications::active).thenReturn(active);
			specs.when(() -> ProductSpecifications.allOf(List.of(active))).thenReturn(combined);

			Page<Product> result = searcher.search(new ProductFilter(null, null, null, null, null), pageable);

			assertThat(result).isSameAs(expected);
			specs.verify(ProductSpecifications::active);
			specs.verify(() -> ProductSpecifications.allOf(List.of(active)));
			specs.verifyNoMoreInteractions();
			verify(repository).findAll(combined, pageable);
		}
	}

	@Test
	@DisplayName("builds all applicable specs and trims text criteria")
	void search_withAllCriteria_buildsAllSpecs() {
		Pageable pageable = PageRequest.of(1, 5);
		Page<Product> expected = new PageImpl<>(List.of());
		Specification<Product> active = specMock();
		Specification<Product> search = specMock();
		Specification<Product> category = specMock();
		Specification<Product> min = specMock();
		Specification<Product> max = specMock();
		Specification<Product> stock = specMock();
		Specification<Product> combined = specMock();
		when(repository.findAll(anySpec(), eq(pageable))).thenReturn(expected);

		try (MockedStatic<ProductSpecifications> specs = mockStatic(ProductSpecifications.class)) {
			specs.when(ProductSpecifications::active).thenReturn(active);
			specs.when(() -> ProductSpecifications.search("laptop")).thenReturn(search);
			specs.when(() -> ProductSpecifications.hasCategory("tech")).thenReturn(category);
			specs.when(() -> ProductSpecifications.priceAtLeast(new BigDecimal("10.00"))).thenReturn(min);
			specs.when(() -> ProductSpecifications.priceAtMost(new BigDecimal("99.99"))).thenReturn(max);
			specs.when(ProductSpecifications::inStock).thenReturn(stock);
			specs.when(() -> ProductSpecifications.allOf(List.of(active, search, category, min, max, stock)))
				.thenReturn(combined);

			Page<Product> result = searcher.search(new ProductFilter("  laptop  ", " tech ", new BigDecimal("10.00"),
					new BigDecimal("99.99"), Boolean.TRUE), pageable);

			assertThat(result).isSameAs(expected);
			specs.verify(() -> ProductSpecifications.search("laptop"));
			specs.verify(() -> ProductSpecifications.hasCategory("tech"));
			specs.verify(() -> ProductSpecifications.priceAtLeast(new BigDecimal("10.00")));
			specs.verify(() -> ProductSpecifications.priceAtMost(new BigDecimal("99.99")));
			specs.verify(ProductSpecifications::inStock);
			verify(repository).findAll(combined, pageable);
		}
	}

	@Test
	@DisplayName("ignores blank text criteria and false inStock")
	void search_withBlankCriteria_ignoresThem() {
		Pageable pageable = PageRequest.of(0, 10);
		Specification<Product> active = specMock();
		Specification<Product> combined = specMock();
		when(repository.findAll(anySpec(), eq(pageable))).thenReturn(Page.empty(pageable));

		try (MockedStatic<ProductSpecifications> specs = mockStatic(ProductSpecifications.class)) {
			specs.when(ProductSpecifications::active).thenReturn(active);
			specs.when(() -> ProductSpecifications.allOf(List.of(active))).thenReturn(combined);

			searcher.search(new ProductFilter("   ", " ", null, null, Boolean.FALSE), pageable);

			specs.verify(ProductSpecifications::active);
			specs.verify(() -> ProductSpecifications.allOf(List.of(active)));
			specs.verifyNoMoreInteractions();
		}
	}

	@SuppressWarnings("unchecked")
	private static Specification<Product> specMock() {
		return mock(Specification.class);
	}

	@SuppressWarnings("unchecked")
	private static Specification<Product> anySpec() {
		return any(Specification.class);
	}

}
