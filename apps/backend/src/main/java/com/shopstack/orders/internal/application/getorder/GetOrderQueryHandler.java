package com.shopstack.orders.internal.application.getorder;

import com.shopstack.orders.internal.application.OrderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class GetOrderQueryHandler {

	private final GetOrder useCase;

	public OrderResponse handle(@Valid GetOrderQuery query) {
		return useCase.handle(query);
	}

}
