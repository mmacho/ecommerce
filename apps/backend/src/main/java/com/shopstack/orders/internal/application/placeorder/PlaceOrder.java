package com.shopstack.orders.internal.application.placeorder;

import com.shopstack.catalog.api.ProductSnapshot;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlaceOrder {

	private final OrderRepository repository;

	private final CatalogApi catalog;

	private final PaymentApi payments;

	private final ApplicationEventPublisher events;

	@Transactional
	public OrderResponse handle(PlaceOrderCommand command) {

		validate(command);
		Optional<Order> replay = findIdempotentReplay(command.userId(), command.idempotencyKey());
		if (replay.isPresent()) {
			return OrderResponses.from(replay.get());
		}

		Order order = Order.create(command.userId(), command.customerEmail(), command.idempotencyKey());
		reserveAndAttachItems(order, command);
		repository.save(order);

		PaymentApi.PaymentIntentView intent = payments
			.createIntent(new PaymentApi.CreatePaymentIntentCommand(order.getId(), command.userId(),
					command.customerEmail(), order.getTotal(), "pay-" + command.idempotencyKey()));
		order.attachPaymentIntent(intent.id());

		events.publishEvent(
				new OrderCreatedEvent(order.getId(), command.userId(), command.customerEmail(), order.getTotal(),
						order.getItems()
							.stream()
							.map(item -> new OrderCreatedEvent.Line(item.getProductId(), item.getProductName(),
									item.getQuantity(), item.getUnitPrice()))
							.toList(),
						Instant.now()));
		log.info("Order {} created for user {}", order.getId(), command.userId());
		return OrderResponses.from(order);
	}

	private void validate(PlaceOrderCommand command) {

		if (command.idempotencyKey() == null || command.idempotencyKey().isBlank()) {
			throw new ApiException.BadRequest("The Idempotency-Key header is required.");
		}
		if (command.lines().isEmpty()) {
			throw new ApiException.BadRequest("An order needs at least one line.");
		}
	}

	private Optional<Order> findIdempotentReplay(UUID userId, String idempotencyKey) {

		Optional<Order> existing = repository.findByIdempotencyKey(idempotencyKey);
		if (existing.isEmpty()) {
			return Optional.empty();
		}
		Order order = existing.get();
		if (!order.getUserId().equals(userId)) {
			throw new ApiException.Conflict("That Idempotency-Key was already used by another customer.");
		}
		log.info("Idempotent replay for order {}", order.getId());
		return existing;
	}

	private void reserveAndAttachItems(Order order, PlaceOrderCommand command) {

		Map<UUID, Integer> quantities = new LinkedHashMap<>();
		command.lines().forEach(line -> quantities.merge(line.productId(), line.quantity(), Integer::sum));
		quantities.forEach((productId, quantity) -> {
			ProductSnapshot snapshot = catalog.reserveStock(productId, quantity);
			order.addItem(new OrderItem(snapshot.id(), snapshot.name(), quantity, snapshot.price()));
		});
	}

}
