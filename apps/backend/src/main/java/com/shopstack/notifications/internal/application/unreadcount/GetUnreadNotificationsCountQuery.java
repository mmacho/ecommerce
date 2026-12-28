package com.shopstack.notifications.internal.application.unreadcount;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record GetUnreadNotificationsCountQuery(@NotNull UUID userId) {
}
