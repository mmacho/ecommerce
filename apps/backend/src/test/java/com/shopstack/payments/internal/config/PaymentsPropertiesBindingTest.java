package com.shopstack.payments.internal.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Payments Properties Binding")
class PaymentsPropertiesBindingTest {

	@Test
	void bindsWebhookSecret() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.payments.webhook-secret=super-secret")
			.run(context -> assertThat(context.getBean(PaymentsProperties.class).webhookSecret())
				.isEqualTo("super-secret"));
	}

	@Configuration
	@EnableConfigurationProperties(PaymentsProperties.class)
	static class TestConfig {

	}

}
