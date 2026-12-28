package com.shopstack.orders.internal.application.listorders;

import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListOrders {

	private final OrderRepository repository;

	@Transactional(readOnly = true)
	public Page<OrderResponse> handle(ListOrdersQuery query) {
		Page<Order> page = repository.findByUserId(query.userId(), query.pageable());
		List<UUID> ids = page.getContent().stream().map(Order::getId).toList();
		if (ids.isEmpty()) {
			return page.map(OrderResponses::from);
		}
		Map<UUID, Order> byId = repository.findWithItemsByIdIn(ids)
			.stream()
			.collect(Collectors.toMap(Order::getId, Function.identity()));
		return page.map(order -> OrderResponses.from(byId.getOrDefault(order.getId(), order)));
	}

}
