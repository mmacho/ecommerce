package com.shopstack.orders.internal.service;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.domain.OrderStatus;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import com.shopstack.shared.error.ApiException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OrderService {

  private static final Logger log = LoggerFactory.getLogger(OrderService.class);

  private final OrderRepository orders;
  private final CatalogApi catalog;
  private final PaymentApi payments;
  private final ApplicationEventPublisher events;

  public OrderService(
      OrderRepository orders,
      CatalogApi catalog,
      PaymentApi payments,
      ApplicationEventPublisher events) {
    this.orders = orders;
    this.catalog = catalog;
    this.payments = payments;
    this.events = events;
  }

  /**
   * Creates an order exactly once per idempotency key.
   *
   * <p>Stock is reserved inside the same transaction as the order insert. If anything fails
   * afterwards (payment intent creation, event publication), the whole unit rolls back and the
   * reserved stock is restored by the database transaction, not by ad-hoc compensation code.
   */
  @Transactional
  public Order placeOrder(
      UUID userId, String customerEmail, String idempotencyKey, List<Line> requestedLines) {
    if (idempotencyKey == null || idempotencyKey.isBlank()) {
      throw new ApiException.BadRequest("The Idempotency-Key header is required.");
    }
    if (requestedLines == null || requestedLines.isEmpty()) {
      throw new ApiException.BadRequest("An order needs at least one line.");
    }

    var existing = orders.findByIdempotencyKey(idempotencyKey);
    if (existing.isPresent()) {
      Order order = existing.get();
      if (!order.getUserId().equals(userId)) {
        throw new ApiException.Conflict(
            "That Idempotency-Key was already used by another customer.");
      }
      log.info("Idempotent replay for order {} (key {})", order.getId(), idempotencyKey);
      return order;
    }

    // Merge duplicated product lines before touching stock.
    Map<UUID, Integer> quantities = new LinkedHashMap<>();
    requestedLines.forEach(
        line -> quantities.merge(line.productId(), line.quantity(), Integer::sum));

    Order order = Order.create(userId, customerEmail, idempotencyKey);
    quantities.forEach((productId, quantity) -> {
      CatalogApi.ProductSnapshot snapshot = catalog.reserveStock(productId, quantity);
      order.addItem(new OrderItem(snapshot.id(), snapshot.name(), quantity, snapshot.price()));
    });
    orders.save(order);

    PaymentApi.PaymentIntentView intent =
        payments.createIntent(
            new PaymentApi.CreatePaymentIntentCommand(
                order.getId(), userId, customerEmail, order.getTotal(), "pay-" + idempotencyKey));
    order.attachPaymentIntent(intent.id());

    List<OrderCreatedEvent.Line> eventLines =
        order.getItems().stream()
            .map(item ->
                new OrderCreatedEvent.Line(
                    item.getProductId(),
                    item.getProductName(),
                    item.getQuantity(),
                    item.getUnitPrice()))
            .toList();
    events.publishEvent(
        new OrderCreatedEvent(
            order.getId(), userId, customerEmail, order.getTotal(), eventLines, Instant.now()));
    return order;
  }

  public Page<Order> listOrders(UUID userId, Pageable pageable) {
    return orders.findByUserId(userId, pageable);
  }

  public Order getOrder(UUID orderId, UUID requesterId, boolean admin) {
    Order order =
        orders
            .findWithItemsById(orderId)
            .orElseThrow(() -> new ApiException.NotFound("Order %s not found".formatted(orderId)));
    if (!admin && !order.getUserId().equals(requesterId)) {
      throw new ApiException.Forbidden("You cannot inspect another customer's order.");
    }
    return order;
  }

  @Transactional
  public Order cancel(UUID orderId, UUID requesterId, boolean admin) {
    Order order =
        orders
            .findWithItemsById(orderId)
            .orElseThrow(() -> new ApiException.NotFound("Order %s not found".formatted(orderId)));
    if (!admin && !order.getUserId().equals(requesterId)) {
      throw new ApiException.Forbidden("You cannot cancel another customer's order.");
    }
    order.cancel();
    if (order.getPaymentIntentId() != null) {
      payments.cancelIntent(order.getPaymentIntentId());
    }
    order.getItems().forEach(item -> catalog.releaseStock(item.getProductId(), item.getQuantity()));
    return order;
  }

  /**
   * Payment callback: order becomes PAID. Stock stays reserved because the sale is final.
   *
   * <p>Idempotent by state check; duplicate events are ignored.
   */
  @ApplicationModuleListener
  public void onPaymentSucceeded(PaymentSucceededEvent event) {
    orders
        .findWithItemsById(event.orderId())
        .ifPresentOrElse(
            order -> {
              if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                log.info(
                    "Ignoring PaymentSucceededEvent for order {} in status {}",
                    order.getId(),
                    order.getStatus());
                return;
              }
              order.markPaid();
            },
            () -> log.warn("Payment succeeded for unknown order {}", event.orderId()));
  }

  /**
   * Payment callback: order fails and the reservation is compensated.
   *
   * <p>Idempotent by state check; the release runs at most once because only the transition from
   * PENDING_PAYMENT performs it.
   */
  @ApplicationModuleListener
  public void onPaymentFailed(PaymentFailedEvent event) {
    orders
        .findWithItemsById(event.orderId())
        .ifPresentOrElse(
            order -> {
              if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                log.info(
                    "Ignoring PaymentFailedEvent for order {} in status {}",
                    order.getId(),
                    order.getStatus());
                return;
              }
              order.markPaymentFailed(event.reason());
              order
                  .getItems()
                  .forEach(item -> catalog.releaseStock(item.getProductId(), item.getQuantity()));
            },
            () -> log.warn("Payment failed for unknown order {}", event.orderId()));
  }

  public record Line(UUID productId, int quantity) {}
}
