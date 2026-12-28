package com.shopstack.orders.internal.application.orderpayment;

import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Order payment command handler")
class OrderPaymentCommandHandlerTest {

	@Mock
	private OrderPaymentUpdater useCase;

	@InjectMocks
	private OrderPaymentCommandHandler handler;

	@Test
	@DisplayName("delegates mark paid command")
	void handleMarkPaid_delegates() {
		MarkOrderPaidCommand command = new MarkOrderPaidCommand(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
				"a@b.com", new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z"));

		handler.handle(command);

		verify(useCase).markPaid(command);
	}

	@Test
	@DisplayName("delegates mark payment failed command")
	void handleMarkPaymentFailed_delegates() {
		MarkOrderPaymentFailedCommand command = new MarkOrderPaymentFailedCommand(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), "a@b.com", new BigDecimal("10.00"), "declined",
				Instant.parse("2026-01-01T00:00:00Z"));

		handler.handle(command);

		verify(useCase).markPaymentFailed(command);
	}

}
