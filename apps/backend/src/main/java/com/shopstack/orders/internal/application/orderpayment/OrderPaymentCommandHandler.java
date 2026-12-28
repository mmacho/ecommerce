package com.shopstack.orders.internal.application.orderpayment;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class OrderPaymentCommandHandler {

	private final OrderPaymentUpdater useCase;

	public void handle(@Valid MarkOrderPaidCommand command) {
		useCase.markPaid(command);
	}

	public void handle(@Valid MarkOrderPaymentFailedCommand command) {
		useCase.markPaymentFailed(command);
	}

}
