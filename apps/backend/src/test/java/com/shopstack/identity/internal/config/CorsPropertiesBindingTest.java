package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Cors Properties Binding")
class CorsPropertiesBindingTest {

	@Test
	void bindsAndDefaults() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.cors.allowed-origins=http://localhost:4200,https://app.example.com")
			.run(context -> assertThat(context.getBean(CorsProperties.class).allowedOrigins())
				.isEqualTo("http://localhost:4200,https://app.example.com"));

		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.run(context -> assertThat(context.getBean(CorsProperties.class).allowedOrigins())
				.isEqualTo("http://localhost:4200"));
	}

	@Configuration
	@EnableConfigurationProperties(CorsProperties.class)
	static class TestConfig {

	}

}
