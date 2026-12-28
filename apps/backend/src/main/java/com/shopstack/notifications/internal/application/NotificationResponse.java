package com.shopstack.notifications.internal.application;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record NotificationResponse(UUID id, @Nullable UUID orderId, String type, String subject, String body,
		boolean read, Instant createdAt, long version) {
}
