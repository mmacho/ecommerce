package com.shopstack.notifications.internal.application.markread;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record MarkNotificationReadCommand(@NotNull UUID notificationId, @NotNull UUID userId,
		@NotNull Long expectedVersion) {
}
