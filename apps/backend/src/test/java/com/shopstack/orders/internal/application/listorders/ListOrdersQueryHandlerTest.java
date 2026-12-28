package com.shopstack.orders.internal.application.listorders;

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
import org.springframework.data.domain.Page;

@ExtendWith(MockitoExtension.class)
@DisplayName("List orders query handler")
class ListOrdersQueryHandlerTest {

	@Mock
	private ListOrders useCase;

	@InjectMocks
	private ListOrdersQueryHandler handler;

	@Test
	@DisplayName("delegates to use case")
	void handle_delegates() {
		ListOrdersQuery query = mock(ListOrdersQuery.class);
		Page<OrderResponse> page = Page.empty();
		when(useCase.handle(query)).thenReturn(page);
		assertThat(handler.handle(query)).isSameAs(page);
	}

}
