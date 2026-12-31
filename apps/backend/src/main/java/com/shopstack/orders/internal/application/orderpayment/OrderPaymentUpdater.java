package com.shopstack.orders.internal.application.orderpayment;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.domain.OrderStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderPaymentUpdater {

	private final OrderRepository repository;

	private final CatalogApi catalog;

	@Transactional
	public void markPaid(MarkOrderPaidCommand command) {
		OrderAccess.findById(repository, command.orderId()).ifPresentOrElse(order -> {
			if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
				log.info("Ignoring paid event for order {} in status {}", order.getId(), order.getStatus());
				return;
			}
			order.markPaid();
		}, () -> log.warn("Payment succeeded for unknown order {}", command.orderId()));
	}

	@Transactional
	public void markPaymentFailed(MarkOrderPaymentFailedCommand command) {
		OrderAccess.findById(repository, command.orderId()).ifPresentOrElse(order -> {
			if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
				log.info("Ignoring failed event for order {} in status {}", order.getId(), order.getStatus());
				return;
			}
			order.markPaymentFailed(command.reason());
			order.getItems().forEach(item -> catalog.releaseStock(item.getProductId(), item.getQuantity()));
		}, () -> log.warn("Payment failed for unknown order {}", command.orderId()));
	}

}
