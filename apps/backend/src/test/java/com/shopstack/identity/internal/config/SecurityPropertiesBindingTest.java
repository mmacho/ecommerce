package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Security Properties Binding")
class SecurityPropertiesBindingTest {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
		.withUserConfiguration(TestConfig.class)
		.withPropertyValues("app.security.jwt-secret=test-secret-with-more-than-32-bytes!!",
				"app.security.jwt-ttl=PT2H");

	@Test
	void bindsSecurityProperties() {
		contextRunner.run(context -> {
			SecurityProperties properties = context.getBean(SecurityProperties.class);
			assertThat(properties.jwtSecret()).isEqualTo("test-secret-with-more-than-32-bytes!!");
			assertThat(properties.jwtTtl()).isEqualTo(Duration.ofHours(2));
		});
	}

	@Test
	void usesDefaultTtlWhenMissing() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.security.jwt-secret=test-secret-with-more-than-32-bytes!!")
			.run(context -> assertThat(context.getBean(SecurityProperties.class).jwtTtl())
				.isEqualTo(Duration.ofHours(8)));
	}

	@Configuration
	@EnableConfigurationProperties(SecurityProperties.class)
	static class TestConfig {

	}

}
