package com.shopstack.notifications.internal.application;

import com.shopstack.notifications.internal.domain.Notification;

public final class NotificationResponseMapper {

	private NotificationResponseMapper() {
	}

	public static NotificationResponse toResponse(Notification notification) {
		return new NotificationResponse(notification.getId(), notification.getOrderId(), notification.getType().name(),
				notification.getSubject(), notification.getBody(), notification.isRead(), notification.getCreatedAt(),
				notification.getVersion() == null ? 0L : notification.getVersion());
	}

}
