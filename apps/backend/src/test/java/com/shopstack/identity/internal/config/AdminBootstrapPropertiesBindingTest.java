package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

@DisplayName("Admin Bootstrap Properties Binding")
class AdminBootstrapPropertiesBindingTest {

	@Test
	void bindsAndDefaults() {
		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.withPropertyValues("app.bootstrap-admin.enabled=true", "app.bootstrap-admin.email=admin@test.dev",
					"app.bootstrap-admin.password=secret", "app.bootstrap-admin.display-name=Admin")
			.run(context -> {
				AdminBootstrapProperties properties = context.getBean(AdminBootstrapProperties.class);
				assertThat(properties.enabled()).isTrue();
				assertThat(properties.email()).isEqualTo("admin@test.dev");
				assertThat(properties.displayName()).isEqualTo("Admin");
			});

		new ApplicationContextRunner().withUserConfiguration(TestConfig.class)
			.run(context -> assertThat(context.getBean(AdminBootstrapProperties.class).displayName())
				.isEqualTo("Administrator"));
	}

	@Configuration
	@EnableConfigurationProperties(AdminBootstrapProperties.class)
	static class TestConfig {

	}

}
