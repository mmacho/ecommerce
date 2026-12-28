package com.shopstack.orders.internal.application.listorders;

import com.shopstack.orders.internal.application.OrderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ListOrdersQueryHandler {

	private final ListOrders useCase;

	public Page<OrderResponse> handle(@Valid ListOrdersQuery query) {
		return useCase.handle(query);
	}

}
