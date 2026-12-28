package com.shopstack.orders.internal.application.cancelorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.application.OrderResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cancel Order Command Handler")
class CancelOrderCommandHandlerTest {

	@Mock
	private CancelOrder useCase;

	@InjectMocks
	private CancelOrderCommandHandler handler;

	@Test
	void handle_delegates() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000020");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		CancelOrderCommand command = new CancelOrderCommand(orderId, 0L, userId, false);
		OrderResponse response = new OrderResponse(orderId, "CANCELLED", new BigDecimal("10.00"), null, null,
				Instant.now(), List.of(), 0L);
		when(useCase.handle(command)).thenReturn(response);
		assertThat(handler.handle(command).status()).isEqualTo("CANCELLED");
	}

}
