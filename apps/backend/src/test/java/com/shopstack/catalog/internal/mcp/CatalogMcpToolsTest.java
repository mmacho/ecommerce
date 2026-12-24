package com.shopstack.catalog.internal.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.service.ProductFilter;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class CatalogMcpToolsTest {

  @Test
  void searchProducts_returnsReadOnlySummaries() {
    CatalogService catalog = mock(CatalogService.class);
    Category category = new Category("books", "Books");
    Product product =
        new Product("Clean Code", "clean-code", "A handbook", new BigDecimal("30.00"), 5, category);
    when(catalog.search(any(ProductFilter.class), any(PageRequest.class)))
        .thenReturn(new PageImpl<>(List.of(product), PageRequest.of(0, 10), 1));

    CatalogMcpTools tools = new CatalogMcpTools(catalog);

    List<CatalogMcpTools.ProductSummary> result = tools.searchProducts("clean", "books", 0, 10);

    assertThat(result).hasSize(1);
    CatalogMcpTools.ProductSummary summary = result.getFirst();
    assertThat(summary.name()).isEqualTo("Clean Code");
    assertThat(summary.slug()).isEqualTo("clean-code");
    assertThat(summary.categorySlug()).isEqualTo("books");
    assertThat(summary.price()).isEqualByComparingTo("30.00");
    verify(catalog).search(any(ProductFilter.class), eq(PageRequest.of(0, 10)));
  }

  @Test
  void getProductDetails_returnsProductSummary() {
    CatalogService catalog = mock(CatalogService.class);
    UUID id = UUID.randomUUID();
    Category category = new Category("books", "Books");
    Product product =
        new Product("Clean Code", "clean-code", "A handbook", new BigDecimal("30.00"), 5, category);
    when(catalog.getEntity(id)).thenReturn(product);

    CatalogMcpTools tools = new CatalogMcpTools(catalog);

    CatalogMcpTools.ProductSummary result = tools.getProductDetails(id);

    assertThat(result.name()).isEqualTo("Clean Code");
    assertThat(result.slug()).isEqualTo("clean-code");
    assertThat(result.categoryName()).isEqualTo("Books");
    verify(catalog).getEntity(id);
  }
}
