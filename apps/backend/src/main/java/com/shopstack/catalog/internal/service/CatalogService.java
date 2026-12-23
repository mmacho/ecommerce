package com.shopstack.catalog.internal.service;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.CategoryRepository;
import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.domain.ProductRepository;
import com.shopstack.catalog.internal.domain.ProductSpecifications;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService implements CatalogApi {

  private final ProductRepository products;
  private final CategoryRepository categories;

  public CatalogService(ProductRepository products, CategoryRepository categories) {
    this.products = products;
    this.categories = categories;
  }

  public Page<Product> search(ProductFilter filter, Pageable pageable) {
    List<Specification<Product>> specs = new ArrayList<>();
    specs.add(ProductSpecifications.active());
    if (filter.q() != null && !filter.q().isBlank()) {
      specs.add(ProductSpecifications.search(filter.q().trim()));
    }
    if (filter.category() != null && !filter.category().isBlank()) {
      specs.add(ProductSpecifications.hasCategory(filter.category().trim()));
    }
    if (filter.minPrice() != null) {
      specs.add(ProductSpecifications.priceAtLeast(filter.minPrice()));
    }
    if (filter.maxPrice() != null) {
      specs.add(ProductSpecifications.priceAtMost(filter.maxPrice()));
    }
    if (Boolean.TRUE.equals(filter.inStock())) {
      specs.add(ProductSpecifications.inStock());
    }
    return products.findAll(ProductSpecifications.allOf(specs), pageable);
  }

  public Product getEntity(UUID productId) {
    return products
        .findWithCategoryById(productId)
        .filter(Product::isActive)
        .orElseThrow(() -> new ApiException.NotFound("Product %s not found".formatted(productId)));
  }

  public List<Category> listCategories() {
    return categories.findAll();
  }

  @Transactional
  public Product create(
      String name,
      String slug,
      String description,
      BigDecimal price,
      int stock,
      String categorySlug) {
    if (products.existsBySlug(slug)) {
      throw new ApiException.Conflict("A product with slug '%s' already exists".formatted(slug));
    }
    Category category = findCategory(categorySlug);
    return products.save(new Product(name, slug, description, price, stock, category));
  }

  @Transactional
  public Product update(
      UUID productId,
      String name,
      String description,
      BigDecimal price,
      int stock,
      String categorySlug) {
    Product product = getEntity(productId);
    Category category = findCategory(categorySlug);
    product.updateDetails(name, description, price, stock, category);
    return product;
  }

  @Override
  @Transactional
  public ProductSnapshot reserveStock(UUID productId, int quantity) {
    Product product = getEntity(productId);
    product.reserve(quantity);
    // Flush now: the optimistic-lock failure must surface while we can still map it to 409.
    products.flush();
    return snapshot(product);
  }

  @Override
  @Transactional
  public void releaseStock(UUID productId, int quantity) {
    Product product =
        products
            .findById(productId)
            .orElseThrow(
                () -> new ApiException.NotFound("Product %s not found".formatted(productId)));
    product.release(quantity);
  }

  @Override
  public ProductSnapshot getProduct(UUID productId) {
    return snapshot(getEntity(productId));
  }

  private Category findCategory(String slug) {
    return categories
        .findBySlug(slug)
        .orElseThrow(() -> new ApiException.NotFound("Category '%s' not found".formatted(slug)));
  }

  private static ProductSnapshot snapshot(Product product) {
    return new ProductSnapshot(
        product.getId(), product.getName(), product.getPrice(), product.getStock());
  }
}
