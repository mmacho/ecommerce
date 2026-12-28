package com.shopstack.orders.internal.application.getorder;

import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.application.OrderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetOrder {

	private final OrderRepository repository;

	@Transactional(readOnly = true)
	public OrderResponse handle(GetOrderQuery query) {
		return OrderResponses
			.from(OrderAccess.findForRequester(repository, query.orderId(), query.requesterId(), query.admin()));
	}

}
