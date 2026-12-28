package com.shopstack.catalog.internal.application.find;

import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.application.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class FindProductQueryHandler {

	private final ProductFinder productFinder;

	private final ProductResponseMapper mapper;

	public ProductResponse handle(@Valid FindProductQuery query) {
		return mapper.toResponse(productFinder.activeById(query.productId()));
	}

}
