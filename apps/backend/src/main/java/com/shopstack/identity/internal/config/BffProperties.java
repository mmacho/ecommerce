package com.shopstack.identity.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.security.bff")
public record BffProperties(@DefaultValue("false") boolean enabled, String issuer, String clientId, String clientSecret,
		String redirectUri, String postLogoutRedirectUri, @DefaultValue("shopstack_session") String cookieName,
		@DefaultValue("28800") long sessionTtlSeconds, @DefaultValue("true") boolean cookieSecure) {
}
