package com.shopstack.orders.internal.application.cancelorder;

import com.shopstack.orders.internal.application.OrderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class CancelOrderCommandHandler {

	private final CancelOrder useCase;

	public OrderResponse handle(@Valid CancelOrderCommand command) {
		return useCase.handle(command);
	}

}
