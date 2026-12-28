package com.shopstack.catalog.internal.application.search;

import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.application.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class SearchProductsQueryHandler {

	private final ProductSearcher searcher;

	private final ProductResponseMapper mapper;

	public Page<ProductResponse> handle(@Valid SearchProductsQuery query) {
		return searcher.search(query.filter(), query.pageable()).map(mapper::toResponse);
	}

}
