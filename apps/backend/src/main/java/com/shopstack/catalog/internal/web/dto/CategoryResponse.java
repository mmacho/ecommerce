package com.shopstack.catalog.internal.web.dto;

import com.shopstack.catalog.internal.domain.Category;

public record CategoryResponse(String slug, String name) {

  public static CategoryResponse from(Category category) {
    return new CategoryResponse(category.getSlug(), category.getName());
  }
}
