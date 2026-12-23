package com.shopstack.notifications.internal.service;

import com.shopstack.notifications.internal.domain.NotificationType;
import com.shopstack.orders.events.OrderCreatedEvent;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Reactive side of the monolith: it only knows public events, never the producing modules'
 * internals.
 */
@Component
public class NotificationListener {

  private final NotificationService notifications;

  public NotificationListener(NotificationService notifications) {
    this.notifications = notifications;
  }

  @ApplicationModuleListener
  public void onOrderCreated(OrderCreatedEvent event) {
    notifications.notifyUser(
        event.userId(),
        event.orderId(),
        NotificationType.ORDER_CREATED,
        "Pedido recibido",
        "Hemos recibido tu pedido por %s. Estamos esperando el pago.".formatted(event.total()),
        event.customerEmail());
  }

  @ApplicationModuleListener
  public void onPaymentSucceeded(PaymentSucceededEvent event) {
    notifications.notifyUser(
        event.userId(),
        event.orderId(),
        NotificationType.PAYMENT_SUCCEEDED,
        "Pago confirmado",
        "Tu pago de %s se ha confirmado. ¡Gracias por tu compra!".formatted(event.amount()),
        event.customerEmail());
  }

  @ApplicationModuleListener
  public void onPaymentFailed(PaymentFailedEvent event) {
    notifications.notifyUser(
        event.userId(),
        event.orderId(),
        NotificationType.PAYMENT_FAILED,
        "Pago rechazado",
        "No pudimos procesar tu pago de %s (%s). El stock reservado se ha liberado."
            .formatted(event.amount(), event.reason()),
        event.customerEmail());
  }
}
