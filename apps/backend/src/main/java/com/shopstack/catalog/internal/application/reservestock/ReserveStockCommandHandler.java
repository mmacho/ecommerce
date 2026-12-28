package com.shopstack.catalog.internal.application.reservestock;

import com.shopstack.catalog.api.ProductSnapshot;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ReserveStockCommandHandler {

	private final ReserveStock useCase;

	public ProductSnapshot handle(@Valid ReserveStockCommand command) {
		return useCase.handle(command);
	}

}
