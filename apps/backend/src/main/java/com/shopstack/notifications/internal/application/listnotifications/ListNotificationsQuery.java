package com.shopstack.notifications.internal.application.listnotifications;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public record ListNotificationsQuery(@NotNull UUID userId, @NotNull Pageable pageable) {
}
