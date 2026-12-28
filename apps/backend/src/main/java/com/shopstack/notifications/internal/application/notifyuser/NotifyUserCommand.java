package com.shopstack.notifications.internal.application.notifyuser;

import com.shopstack.notifications.internal.domain.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record NotifyUserCommand(@NotNull UUID userId, @Nullable UUID orderId, @NotNull NotificationType type,
		@NotBlank String subject, @NotBlank String body, @Nullable String email) {
}
