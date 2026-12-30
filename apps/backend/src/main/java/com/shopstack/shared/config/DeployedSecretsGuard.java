package com.shopstack.shared.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@Profile("!local & !test")
class DeployedSecretsGuard {

	static final String DEFAULT_JWT_SECRET = "change-me-in-prod-32-bytes-minimum!!";

	static final String DEFAULT_WEBHOOK_SECRET = "shopstack-webhook-secret";

	@Bean
	ApplicationRunner deployedSecretsCheck(Environment environment) {
		return args -> validate(environment);
	}

	void validate(Environment environment) {
		requireSecret(environment, "app.security.jwt-secret", DEFAULT_JWT_SECRET,
				"app.security.jwt-secret must be set to a non-default value outside local/test profiles.");
		requireSecret(environment, "app.payments.webhook-secret", DEFAULT_WEBHOOK_SECRET,
				"app.payments.webhook-secret must be set to a non-default value outside local/test profiles.");
		validateBff(environment);
	}

	private static void validateBff(Environment environment) {
		boolean bffEnabled = Boolean.parseBoolean(environment.getProperty("app.security.bff.enabled", "false"));
		if (!bffEnabled) {
			return;
		}
		requireNonBlank(environment, "app.security.bff.issuer");
		requireNonBlank(environment, "app.security.bff.client-id");
		requireNonBlank(environment, "app.security.bff.client-secret");
		requireNonBlank(environment, "app.security.bff.redirect-uri");
	}

	private static void requireSecret(Environment environment, String key, String forbiddenDefault, String message) {
		String value = environment.getProperty(key);
		if (value == null || value.isBlank() || forbiddenDefault.equals(value)) {
			throw new IllegalStateException(message);
		}
	}

	private static void requireNonBlank(Environment environment, String key) {
		String value = environment.getProperty(key);
		if (value == null || value.isBlank()) {
			throw new IllegalStateException(key + " must be set when BFF auth is enabled outside local/test profiles.");
		}
	}

}
