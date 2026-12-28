package com.shopstack.catalog.internal.application.listcategories;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.CategoryRepository;
import com.shopstack.catalog.internal.application.CategoryResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListCategories {

	private final CategoryRepository repository;

	@Transactional(readOnly = true)
	public List<CategoryResponse> handle(ListCategoriesQuery query) {
		return repository.findAll().stream().map(this::toResponse).toList();
	}

	private CategoryResponse toResponse(Category category) {
		return new CategoryResponse(category.getSlug(), category.getName());
	}

}
