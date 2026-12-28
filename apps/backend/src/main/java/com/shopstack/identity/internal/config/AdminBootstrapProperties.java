package com.shopstack.identity.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.bootstrap-admin")
public record AdminBootstrapProperties(@DefaultValue("false") boolean enabled, @DefaultValue("") String email,
		@DefaultValue("") String password, @DefaultValue("Administrator") String displayName) {
}
