package com.shopstack.catalog.internal.application.create;

import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.application.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CreateProductCommandHandler {

	private final ProductCreator productCreator;

	private final ProductResponseMapper mapper;

	public ProductResponse handle(@Valid CreateProductCommand command) {
		return mapper.toResponse(productCreator.create(command.name(), command.slug(), command.description(),
				command.price(), command.stock(), command.categorySlug()));
	}

}
