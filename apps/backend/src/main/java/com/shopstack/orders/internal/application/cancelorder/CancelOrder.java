package com.shopstack.orders.internal.application.cancelorder;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelOrder {

	private final OrderRepository repository;

	private final CatalogApi catalog;

	private final PaymentApi payments;

	@Transactional
	public OrderResponse handle(CancelOrderCommand command) {
		Order order = OrderAccess.findForRequester(repository, command.orderId(), command.requesterId(),
				command.admin());
		if (!command.expectedVersion().equals(order.getVersion())) {
			throw new ApiException.PreconditionFailed(
					"Order %s version mismatch. Refresh the resource and retry.".formatted(command.orderId()));
		}
		order.cancel();
		if (order.getPaymentIntentId() != null) {
			payments.cancelIntent(order.getPaymentIntentId());
		}
		order.getItems().forEach(item -> catalog.releaseStock(item.getProductId(), item.getQuantity()));
		return OrderResponses.from(order);
	}

}
