package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Integration test (no RANDOM_PORT) showing transactional rollback best practice.
 *
 * <p>
 * Because this test runs in-process (no real HTTP server thread), Spring's test-managed
 * transaction wraps the test execution and rolls back at the end of each test method.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@Transactional
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Catalog Transactional Rollback IT")
class CatalogTransactionalRollbackIT {

	private static final String TMP_ID = "00000000-0000-0000-0000-000000009999";

	private static final String TMP_SLUG = "tmp-rollback-it";

	@Autowired
	JdbcTemplate jdbc;

	@Test
	@Order(1)
	void createsTemporaryRow_visibleInsideTransaction() {
		jdbc.update(
				"insert into catalog.categories (id, slug, name, created_at, updated_at, created_by, updated_by, version) "
						+ "values ('" + TMP_ID + "', '" + TMP_SLUG + "', 'Tmp rollback', now(), now(), null, null, 0)");
		Integer count = jdbc.queryForObject("select count(*) from catalog.categories where slug = '" + TMP_SLUG + "'",
				Integer.class);
		assertThat(count).isEqualTo(1);
	}

	@Test
	@Order(2)
	void previousTestData_wasRolledBack() {
		Integer count = jdbc.queryForObject("select count(*) from catalog.categories where slug = '" + TMP_SLUG + "'",
				Integer.class);
		assertThat(count).isZero();
	}

}
