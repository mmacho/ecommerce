package com.shopstack.catalog.internal.application.update;

import com.shopstack.catalog.internal.application.ProductResponseMapper;
import com.shopstack.catalog.internal.application.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class UpdateProductCommandHandler {

	private final ProductUpdater productUpdater;

	private final ProductResponseMapper mapper;

	public ProductResponse handle(@Valid UpdateProductCommand command) {
		return mapper.toResponse(productUpdater.update(command.productId(), command.expectedVersion(), command.name(),
				command.description(), command.price(), command.stock(), command.categorySlug()));
	}

}
