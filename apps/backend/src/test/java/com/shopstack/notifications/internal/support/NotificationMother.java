package com.shopstack.notifications.internal.support;

import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationType;
import java.util.UUID;

public final class NotificationMother {

	public static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	public static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	private NotificationMother() {
	}

	public static Notification orderPaid() {
		return new Notification(USER_ID, ORDER_ID, NotificationType.ORDER_CREATED, "Order created",
				"Your order was created.");
	}

}
