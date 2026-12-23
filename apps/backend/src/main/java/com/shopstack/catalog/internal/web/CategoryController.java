package com.shopstack.catalog.internal.web;

import com.shopstack.catalog.internal.service.CatalogService;
import com.shopstack.catalog.internal.web.dto.CategoryResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/categories")
class CategoryController {

  private final CatalogService catalog;

  CategoryController(CatalogService catalog) {
    this.catalog = catalog;
  }

  @GetMapping
  List<CategoryResponse> list() {
    return catalog.listCategories().stream().map(CategoryResponse::from).toList();
  }
}
