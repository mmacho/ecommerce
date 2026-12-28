package com.shopstack.catalog.internal.application;

import com.shopstack.catalog.internal.domain.Category;
import com.shopstack.catalog.internal.domain.CategoryRepository;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryFinder {

	private final CategoryRepository repository;

	@Transactional(readOnly = true)
	public Category bySlug(String slug) {
		return repository.findBySlug(slug)
			.orElseThrow(() -> new ApiException.NotFound("Category '%s' not found".formatted(slug)));
	}

}
