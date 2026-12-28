package com.shopstack.orders.internal.listener;

import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaidCommand;
import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaymentFailedCommand;
import com.shopstack.orders.internal.application.orderpayment.OrderPaymentCommandHandler;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderPaymentEventsListener {

	private final OrderPaymentCommandHandler handler;

	@ApplicationModuleListener
	public void onPaymentSucceeded(PaymentSucceededEvent event) {
		handler.handle(new MarkOrderPaidCommand(event.paymentId(), event.orderId(), event.userId(),
				event.customerEmail(), event.amount(), event.occurredAt()));
	}

	@ApplicationModuleListener
	public void onPaymentFailed(PaymentFailedEvent event) {
		handler.handle(new MarkOrderPaymentFailedCommand(event.paymentId(), event.orderId(), event.userId(),
				event.customerEmail(), event.amount(), event.reason(), event.occurredAt()));
	}

}
