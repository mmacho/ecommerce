package com.shopstack.orders.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Order access")
class OrderAccessTest {

	@Test
	@DisplayName("returns order for owner")
	void findForRequester_owner_returnsOrder() {
		OrderRepository repository = mock(OrderRepository.class);
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requesterId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Order order = mock(Order.class);
		when(order.getUserId()).thenReturn(requesterId);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		Order result = OrderAccess.findForRequester(repository, orderId, requesterId, false);

		assertThat(result).isSameAs(order);
	}

	@Test
	@DisplayName("returns order for admin even when different user")
	void findForRequester_admin_returnsOrder() {
		OrderRepository repository = mock(OrderRepository.class);
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order order = mock(Order.class);
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		Order result = OrderAccess.findForRequester(repository, orderId,
				UUID.fromString("00000000-0000-0000-0000-000000000099"), true);

		assertThat(result).isSameAs(order);
	}

	@Test
	@DisplayName("throws not found when order is missing")
	void findForRequester_missing_throwsNotFound() {
		OrderRepository repository = mock(OrderRepository.class);
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> OrderAccess.findForRequester(repository, orderId, UUID.randomUUID(), false))
			.isInstanceOf(ApiException.NotFound.class)
			.hasMessageContaining(orderId.toString());
	}

	@Test
	@DisplayName("throws not found when requester is not owner (no existence oracle)")
	void findForRequester_otherUser_throwsNotFound() {
		OrderRepository repository = mock(OrderRepository.class);
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Order order = mock(Order.class);
		when(order.getUserId()).thenReturn(UUID.fromString("00000000-0000-0000-0000-000000000002"));
		when(repository.findWithItemsById(orderId)).thenReturn(Optional.of(order));

		assertThatThrownBy(() -> OrderAccess.findForRequester(repository, orderId,
				UUID.fromString("00000000-0000-0000-0000-000000000003"), false))
			.isInstanceOf(ApiException.NotFound.class)
			.hasMessageContaining(orderId.toString());
	}

}
