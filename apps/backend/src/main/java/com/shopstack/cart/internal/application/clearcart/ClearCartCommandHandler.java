package com.shopstack.cart.internal.application.clearcart;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ClearCartCommandHandler {

	private final CartClearer clearer;

	public void handle(@Valid ClearCartCommand command) {
		clearer.clear(command.userId());
	}

}
