package com.shopstack.orders.internal.application.getorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.application.OrderResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Get order query handler")
class GetOrderQueryHandlerTest {

	@Mock
	private GetOrder useCase;

	@InjectMocks
	private GetOrderQueryHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		GetOrderQuery query = mock(GetOrderQuery.class);
		OrderResponse response = mock(OrderResponse.class);
		when(useCase.handle(query)).thenReturn(response);
		assertThat(handler.handle(query)).isSameAs(response);
	}

}
