package com.shopstack.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Rate Limit Properties Binding")
class RateLimitPropertiesBindingTest {

	@Test
	void bindsAndDefaults() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.rate-limit.requests-per-minute=120")
			.run(context -> assertThat(context.getBean(RateLimitProperties.class).requestsPerMinute()).isEqualTo(120));

		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.run(context -> assertThat(context.getBean(RateLimitProperties.class).requestsPerMinute()).isEqualTo(60));
	}

	@Configuration
	@EnableConfigurationProperties(RateLimitProperties.class)
	static class TestConfig {

	}

}
