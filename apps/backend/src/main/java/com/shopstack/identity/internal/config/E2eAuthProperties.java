package com.shopstack.identity.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "shopstack.e2e.auth")
public record E2eAuthProperties(@DefaultValue("false") boolean enabled) {
}
