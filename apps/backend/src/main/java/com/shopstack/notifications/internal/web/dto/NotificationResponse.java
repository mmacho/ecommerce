package com.shopstack.notifications.internal.web.dto;

import com.shopstack.notifications.internal.domain.Notification;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
    UUID id,
    UUID orderId,
    String type,
    String subject,
    String body,
    boolean read,
    Instant createdAt) {

  public static NotificationResponse from(Notification notification) {
    return new NotificationResponse(
        notification.getId(),
        notification.getOrderId(),
        notification.getType().name(),
        notification.getSubject(),
        notification.getBody(),
        notification.isRead(),
        notification.getCreatedAt());
  }
}
