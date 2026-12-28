package com.shopstack.catalog.internal.application.releasestock;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ReleaseStockCommandHandler {

	private final ReleaseStock useCase;

	public void handle(@Valid ReleaseStockCommand command) {
		useCase.handle(command);
	}

}
