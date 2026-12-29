package com.shopstack.identity.internal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * M2M (machine-to-machine) trust settings for an external OIDC issuer.
 *
 * <p>
 * Disabled by default. When enabled, issuer and audience must be configured and tokens
 * are validated against the issuer JWKS.
 */
@Validated
@ConfigurationProperties(prefix = "app.security.m2m")
public record M2mProperties(@DefaultValue("false") boolean enabled, String issuer, String audience) {

	public M2mProperties {
		if (enabled) {
			if (issuer == null || issuer.isBlank()) {
				throw new IllegalArgumentException("app.security.m2m.issuer must be configured when M2M is enabled.");
			}
			if (audience == null || audience.isBlank()) {
				throw new IllegalArgumentException("app.security.m2m.audience must be configured when M2M is enabled.");
			}
		}
	}

}
