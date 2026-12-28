package com.shopstack.orders.internal.application.listorders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("List orders")
class ListOrdersTest {

	@Mock
	private OrderRepository repository;

	@InjectMocks
	private ListOrders useCase;

	@Test
	@DisplayName("returns mapped page without extra query when empty")
	void handle_emptyPage_returnsMapped() {
		PageRequest pageable = PageRequest.of(0, 10);
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Page<Order> page = Page.empty(pageable);
		when(repository.findByUserId(userId, pageable)).thenReturn(page);

		Page<OrderResponse> result = useCase.handle(new ListOrdersQuery(userId, pageable));

		assertThat(result).isEmpty();
		verify(repository, never()).findWithItemsByIdIn(ArgumentMatchers.any());
	}

	@Test
	@DisplayName("falls back to original order when loaded map misses id")
	void handle_missingLoadedOrder_fallsBack() {
		PageRequest pageable = PageRequest.of(0, 10);
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		Order order = mock(Order.class);
		when(order.getId()).thenReturn(orderId);
		Page<Order> page = new PageImpl<>(List.of(order), pageable, 1);
		OrderResponse response = mock(OrderResponse.class);
		when(repository.findByUserId(userId, pageable)).thenReturn(page);
		when(repository.findWithItemsByIdIn(List.of(orderId))).thenReturn(List.of());
		try (MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			responses.when(() -> OrderResponses.from(order)).thenReturn(response);

			Page<OrderResponse> result = useCase.handle(new ListOrdersQuery(userId, pageable));

			assertThat(result.getContent()).containsExactly(response);
		}
	}

	@Test
	@DisplayName("returns page mapped with loaded orders when present")
	void handle_withOrders_usesLoadedMap() {
		PageRequest pageable = PageRequest.of(0, 10);
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		Order order = mock(Order.class);
		when(order.getId()).thenReturn(orderId);
		Order loaded = mock(Order.class);
		when(loaded.getId()).thenReturn(orderId);
		Page<Order> page = new PageImpl<>(List.of(order), pageable, 1);
		OrderResponse response = mock(OrderResponse.class);
		when(repository.findByUserId(userId, pageable)).thenReturn(page);
		when(repository.findWithItemsByIdIn(List.of(orderId))).thenReturn(List.of(loaded));
		try (MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			responses.when(() -> OrderResponses.from(loaded)).thenReturn(response);

			Page<OrderResponse> result = useCase.handle(new ListOrdersQuery(userId, pageable));

			assertThat(result.getContent()).containsExactly(response);
		}
	}

}
