package com.shopstack.notifications.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.notifications")
public record NotificationsProperties(@DefaultValue("true") boolean emailEnabled,
		@DefaultValue("no-reply@shopstack.dev") String from) {
}
