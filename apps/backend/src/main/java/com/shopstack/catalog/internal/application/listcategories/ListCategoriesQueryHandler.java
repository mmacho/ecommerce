package com.shopstack.catalog.internal.application.listcategories;

import com.shopstack.catalog.internal.application.CategoryResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ListCategoriesQueryHandler {

	private final ListCategories useCase;

	public List<CategoryResponse> handle(@Valid ListCategoriesQuery query) {
		return useCase.handle(query);
	}

}
