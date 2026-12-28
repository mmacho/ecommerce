package com.shopstack.catalog.internal.web.listcategories;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.catalog.internal.application.listcategories.ListCategoriesQuery;
import com.shopstack.catalog.internal.application.listcategories.ListCategoriesQueryHandler;
import com.shopstack.catalog.internal.application.CategoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CATEGORIES)
@RequiredArgsConstructor
@Tag(name = "Categories", description = "Catalog category operations")
public class ListCategoriesController {

	private final ListCategoriesQueryHandler handler;

	@GetMapping
	@Operation(summary = "List categories", description = "Returns all categories.", operationId = "listCategories")
	@ApiResponse(responseCode = "200", description = "Categories list")
	ResponseEntity<List<CategoryResponse>> list() {
		return ResponseEntity.ok(handler.handle(new ListCategoriesQuery()));
	}

}
