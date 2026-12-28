package com.shopstack.orders.internal.application.placeorder;

import com.shopstack.orders.internal.application.OrderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class PlaceOrderCommandHandler {

	private final PlaceOrder useCase;

	public OrderResponse handle(@Valid PlaceOrderCommand command) {
		return useCase.handle(command);
	}

}
