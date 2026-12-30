package com.shopstack.shared.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

@DisplayName("DeployedSecretsGuard")
class DeployedSecretsGuardTest {

	private final DeployedSecretsGuard guard = new DeployedSecretsGuard();

	@Test
	@DisplayName("rejects default jwt secret")
	void rejectsDefaultJwtSecret() {
		MockEnvironment env = new MockEnvironment()
			.withProperty("app.security.jwt-secret", "change-me-in-prod-32-bytes-minimum!!")
			.withProperty("app.payments.webhook-secret", "real-webhook-secret");

		assertThatThrownBy(() -> guard.validate(env)).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("jwt-secret");
	}

	@Test
	@DisplayName("rejects default webhook secret")
	void rejectsDefaultWebhookSecret() {
		MockEnvironment env = new MockEnvironment()
			.withProperty("app.security.jwt-secret", "real-jwt-secret-32-bytes-minimum!!")
			.withProperty("app.payments.webhook-secret", "shopstack-webhook-secret");

		assertThatThrownBy(() -> guard.validate(env)).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("webhook-secret");
	}

	@Test
	@DisplayName("accepts non-default secrets")
	void acceptsNonDefaultSecrets() {
		MockEnvironment env = new MockEnvironment()
			.withProperty("app.security.jwt-secret", "real-jwt-secret-32-bytes-minimum!!")
			.withProperty("app.payments.webhook-secret", "real-webhook-secret");

		assertThatCode(() -> guard.validate(env)).doesNotThrowAnyException();
	}

	@Test
	@DisplayName("rejects missing bff config when enabled")
	void rejectsMissingBffConfig() {
		MockEnvironment env = new MockEnvironment()
			.withProperty("app.security.jwt-secret", "real-jwt-secret-32-bytes-minimum!!")
			.withProperty("app.payments.webhook-secret", "real-webhook-secret")
			.withProperty("app.security.bff.enabled", "true");

		assertThatThrownBy(() -> guard.validate(env)).isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("bff");
	}

	@Test
	@DisplayName("accepts valid bff config when enabled")
	void acceptsValidBffConfig() {
		MockEnvironment env = new MockEnvironment()
			.withProperty("app.security.jwt-secret", "real-jwt-secret-32-bytes-minimum!!")
			.withProperty("app.payments.webhook-secret", "real-webhook-secret")
			.withProperty("app.security.bff.enabled", "true")
			.withProperty("app.security.bff.issuer", "https://issuer.example.com")
			.withProperty("app.security.bff.client-id", "client")
			.withProperty("app.security.bff.client-secret", "secret")
			.withProperty("app.security.bff.redirect-uri", "https://app.example.com/api/auth/callback");

		assertThatCode(() -> guard.validate(env)).doesNotThrowAnyException();
	}

}
