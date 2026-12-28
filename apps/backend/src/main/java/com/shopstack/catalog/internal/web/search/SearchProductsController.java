package com.shopstack.catalog.internal.web.search;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.catalog.internal.application.search.SearchProductsQuery;
import com.shopstack.catalog.internal.application.search.SearchProductsQueryHandler;
import com.shopstack.catalog.internal.application.ProductFilter;
import com.shopstack.catalog.internal.application.ProductResponse;
import com.shopstack.shared.web.FieldSelector;
import com.shopstack.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.PRODUCTS)
@RequiredArgsConstructor
@Tag(name = "Products", description = "Catalog product operations")
public class SearchProductsController {

	private final SearchProductsQueryHandler handler;

	@GetMapping
	@Operation(summary = "Search products",
			description = "Searches active products. Supports dynamic field projection via 'fields'.",
			operationId = "searchProducts")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Products page"),
			@ApiResponse(responseCode = "400", description = "Invalid request or fields") })
	ResponseEntity<PageResponse<Object>> list(@RequestParam(required = false) String q,
			@RequestParam(required = false) String category, @RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice, @RequestParam(required = false) Boolean inStock,
			@Parameter(description = "Comma-separated fields to return per item (default: all)",
					example = "id,name,price") @RequestParam(required = false) String fields,
			@ParameterObject @PageableDefault(size = 12, sort = "name") Pageable pageable) {
		ProductFilter filter = new ProductFilter(q, category, minPrice, maxPrice, inStock);
		PageResponse<ProductResponse> page = PageResponse
			.from(handler.handle(new SearchProductsQuery(filter, pageable)));
		return ResponseEntity
			.ok(new PageResponse<>(page.content().stream().map(item -> FieldSelector.select(item, fields)).toList(),
					page.page(), page.size(), page.totalElements(), page.totalPages()));
	}

}
