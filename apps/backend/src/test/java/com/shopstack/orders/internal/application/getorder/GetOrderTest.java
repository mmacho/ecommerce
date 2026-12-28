package com.shopstack.orders.internal.application.getorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Get order")
class GetOrderTest {

	@Mock
	private OrderRepository repository;

	@InjectMocks
	private GetOrder useCase;

	@Test
	@DisplayName("returns mapped order for requester")
	void handle_returnsMappedOrder() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requesterId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Order order = mock(Order.class);
		OrderResponse response = mock(OrderResponse.class);
		try (MockedStatic<OrderAccess> access = Mockito.mockStatic(OrderAccess.class);
				MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			access.when(() -> OrderAccess.findForRequester(repository, orderId, requesterId, false)).thenReturn(order);
			responses.when(() -> OrderResponses.from(order)).thenReturn(response);

			OrderResponse result = useCase.handle(new GetOrderQuery(orderId, requesterId, false));

			assertThat(result).isSameAs(response);
		}
	}

}
