package com.shopstack.notifications.internal.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Notifications Properties Binding")
class NotificationsPropertiesBindingTest {

	@Test
	void bindsNotificationsProperties() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.notifications.email-enabled=false", "app.notifications.from=team@shopstack.dev")
			.run(context -> {
				NotificationsProperties properties = context.getBean(NotificationsProperties.class);
				assertThat(properties.emailEnabled()).isFalse();
				assertThat(properties.from()).isEqualTo("team@shopstack.dev");
			});
	}

	@Configuration
	@EnableConfigurationProperties(NotificationsProperties.class)
	static class TestConfig {

	}

}
