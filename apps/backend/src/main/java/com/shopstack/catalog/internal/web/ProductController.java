package com.shopstack.catalog.internal.web;

import com.shopstack.catalog.internal.domain.Product;
import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.service.ProductFilter;
import com.shopstack.catalog.internal.web.dto.CreateProductRequest;
import com.shopstack.catalog.internal.web.dto.ProductResponse;
import com.shopstack.catalog.internal.web.dto.UpdateProductRequest;
import com.shopstack.shared.web.PageResponse;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
class ProductController {

  private final CatalogService catalog;

  ProductController(CatalogService catalog) {
    this.catalog = catalog;
  }

  @GetMapping
  PageResponse<ProductResponse> list(
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String category,
      @RequestParam(required = false) BigDecimal minPrice,
      @RequestParam(required = false) BigDecimal maxPrice,
      @RequestParam(required = false) Boolean inStock,
      @PageableDefault(size = 12, sort = "name") Pageable pageable) {
    var filter = new ProductFilter(q, category, minPrice, maxPrice, inStock);
    return PageResponse.from(catalog.search(filter, pageable).map(ProductResponse::from));
  }

  @GetMapping("/{id}")
  ProductResponse get(@PathVariable UUID id) {
    return ProductResponse.from(catalog.getEntity(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN')")
  ProductResponse create(@Valid @RequestBody CreateProductRequest request) {
    Product product =
        catalog.create(
            request.name(),
            request.slug(),
            request.description(),
            request.price(),
            request.stock(),
            request.categorySlug());
    return ProductResponse.from(product);
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  ProductResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateProductRequest request) {
    Product product =
        catalog.update(
            id,
            request.name(),
            request.description(),
            request.price(),
            request.stock(),
            request.categorySlug());
    return ProductResponse.from(product);
  }
}
