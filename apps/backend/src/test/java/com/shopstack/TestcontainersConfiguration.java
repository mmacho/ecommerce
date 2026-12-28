package com.shopstack;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * A single PostgreSQL container shared by every Spring test context in the JVM.
 *
 * <p>
 * Spring Boot manages the container lifecycle via {@code @ServiceConnection}. The static
 * field keeps one container reused across cached Spring contexts, so the suite stays fast
 * while still using the real database (Flyway migrations included).
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@SuppressWarnings("resource")
	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
		.withCommand("postgres", "-c", "max_connections=300");

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {

		return POSTGRES;
	}

}
