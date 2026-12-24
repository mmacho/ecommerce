package com.shopstack.catalog.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.CategoryRepository;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

class CatalogServiceTest {

  private final ProductRepository products = mock(ProductRepository.class);
  private final CategoryRepository categories = mock(CategoryRepository.class);
  private final CatalogService service = new CatalogService(products, categories);

  private Category category() {
    return new Category("keyboards", "Keyboards");
  }

  private Product product(Category cat) {
    return new Product("K1", "k1", "desc", new BigDecimal("10.00"), 5, cat);
  }

  @Test
  void search_appliesFilters() {
    when(products.findAll(any(Specification.class), eq(Pageable.unpaged())))
        .thenReturn(new PageImpl<>(List.of()));
    Page<Product> page =
        service.search(
            new ProductFilter(
                "key", "keyboards", new BigDecimal("1.00"), new BigDecimal("20.00"), true),
            Pageable.unpaged());
    assertThat(page.getContent()).isEmpty();
    verify(products).findAll(any(Specification.class), eq(Pageable.unpaged()));
  }

  @Test
  void search_worksWithEmptyFilter() {
    when(products.findAll(any(Specification.class), eq(Pageable.unpaged())))
        .thenReturn(Page.empty());
    Page<Product> page =
        service.search(new ProductFilter(null, " ", null, null, false), Pageable.unpaged());
    assertThat(page).isEmpty();
  }

  @Test
  void getEntity_returnsActiveProduct() {
    Category cat = category();
    Product p = product(cat);
    UUID id = UUID.randomUUID();
    when(products.findWithCategoryById(id)).thenReturn(Optional.of(p));
    assertThat(service.getEntity(id)).isSameAs(p);
  }

  @Test
  void getEntity_missingThrowsNotFound() {
    UUID id = UUID.randomUUID();
    when(products.findWithCategoryById(id)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.getEntity(id)).isInstanceOf(ApiException.NotFound.class);
  }

  @Test
  void create_rejectsDuplicateSlug() {
    when(products.existsBySlug("k1")).thenReturn(true);
    assertThatThrownBy(() -> service.create("K1", "k1", "d", BigDecimal.ONE, 1, "keyboards"))
        .isInstanceOf(ApiException.Conflict.class);
  }

  @Test
  void create_savesProduct() {
    when(products.existsBySlug("k1")).thenReturn(false);
    when(categories.findBySlug("keyboards")).thenReturn(Optional.of(category()));
    when(products.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

    Product p = service.create("K1", "k1", "d", new BigDecimal("10.00"), 5, "keyboards");

    assertThat(p.getName()).isEqualTo("K1");
    assertThat(p.getCategory().getSlug()).isEqualTo("keyboards");
  }

  @Test
  void update_updatesProduct() {
    Category cat = category();
    Product p = product(cat);
    UUID id = UUID.randomUUID();
    when(products.findWithCategoryById(id)).thenReturn(Optional.of(p));
    when(categories.findBySlug("keyboards")).thenReturn(Optional.of(cat));

    Product updated = service.update(id, "K2", "d2", new BigDecimal("12.00"), 7, "keyboards");

    assertThat(updated.getName()).isEqualTo("K2");
    assertThat(updated.getStock()).isEqualTo(7);
  }

  @Test
  void reserveStock_reservesAndFlushes() {
    Category cat = category();
    Product p = product(cat);
    UUID id = UUID.randomUUID();
    when(products.findWithCategoryById(id)).thenReturn(Optional.of(p));

    CatalogApi.ProductSnapshot snap = service.reserveStock(id, 2);

    assertThat(snap.name()).isEqualTo("K1");
    assertThat(p.getStock()).isEqualTo(3);
    verify(products).flush();
  }

  @Test
  void releaseStock_releases() {
    Category cat = category();
    Product p = product(cat);
    UUID id = UUID.randomUUID();
    when(products.findById(id)).thenReturn(Optional.of(p));

    service.releaseStock(id, 2);

    assertThat(p.getStock()).isEqualTo(7);
  }

  @Test
  void releaseStock_missingThrows() {
    UUID id = UUID.randomUUID();
    when(products.findById(id)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.releaseStock(id, 1)).isInstanceOf(ApiException.NotFound.class);
  }

  @Test
  void getProduct_returnsSnapshot() {
    Category cat = category();
    Product p = product(cat);
    UUID id = UUID.randomUUID();
    when(products.findWithCategoryById(id)).thenReturn(Optional.of(p));

    CatalogApi.ProductSnapshot snap = service.getProduct(id);

    assertThat(snap.name()).isEqualTo("K1");
    assertThat(snap.price()).isEqualByComparingTo("10.00");
  }
}
