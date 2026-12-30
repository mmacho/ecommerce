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
		String jwtSecret = environment.getProperty("app.security.jwt-secret");
		if (jwtSecret == null || jwtSecret.isBlank() || DEFAULT_JWT_SECRET.equals(jwtSecret)) {
			throw new IllegalStateException(
					"app.security.jwt-secret must be set to a non-default value outside local/test profiles.");
		}

		String webhookSecret = environment.getProperty("app.payments.webhook-secret");
		if (webhookSecret == null || webhookSecret.isBlank() || DEFAULT_WEBHOOK_SECRET.equals(webhookSecret)) {
			throw new IllegalStateException(
					"app.payments.webhook-secret must be set to a non-default value outside local/test profiles.");
		}
	}

}
