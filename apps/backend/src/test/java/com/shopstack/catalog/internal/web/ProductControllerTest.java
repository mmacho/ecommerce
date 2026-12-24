package com.shopstack.catalog.internal.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.service.ProductFilter;
import com.shopstack.catalog.internal.web.dto.CreateProductRequest;
import com.shopstack.catalog.internal.web.dto.ProductResponse;
import com.shopstack.catalog.internal.web.dto.UpdateProductRequest;
import com.shopstack.shared.web.PageResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

class ProductControllerTest {

  private final CatalogService catalog = mock(CatalogService.class);
  private final ProductController controller = new ProductController(catalog);

  private Product product() {
    Category cat = new Category("keyboards", "Keyboards");
    return new Product("K1", "k1", "desc", new BigDecimal("10.00"), 5, cat);
  }

  @Test
  void list_returnsPageResponse() {
    Product p = product();
    when(catalog.search(
            org.mockito.ArgumentMatchers.any(ProductFilter.class),
            org.mockito.ArgumentMatchers.any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(p)));
    PageResponse<ProductResponse> response =
        controller.list("k", "keyboards", BigDecimal.ONE, BigDecimal.TEN, true, Pageable.unpaged());
    assertThat(response.content()).hasSize(1);
    assertThat(response.content().getFirst().name()).isEqualTo("K1");
  }

  @Test
  void get_returnsProduct() {
    UUID id = UUID.randomUUID();
    Product p = product();
    when(catalog.getEntity(id)).thenReturn(p);
    ProductResponse response = controller.get(id);
    assertThat(response.name()).isEqualTo("K1");
  }

  @Test
  void create_delegatesToService() {
    Product p = product();
    when(catalog.create("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards")).thenReturn(p);
    ProductResponse response =
        controller.create(
            new CreateProductRequest("K1", "k1", "desc", new BigDecimal("10.00"), 5, "keyboards"));
    assertThat(response.slug()).isEqualTo("k1");
  }

  @Test
  void update_delegatesToService() {
    UUID id = UUID.randomUUID();
    Product p = product();
    when(catalog.update(id, "K2", "d2", new BigDecimal("12.00"), 7, "keyboards")).thenReturn(p);
    ProductResponse response =
        controller.update(
            id, new UpdateProductRequest("K2", "d2", new BigDecimal("12.00"), 7, "keyboards"));
    assertThat(response.name()).isEqualTo("K1");
  }
}
