package com.shopstack;

import java.net.http.HttpClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for full-context integration tests (real PostgreSQL via Testcontainers).
 *
 * <p>
 * Use for end-to-end HTTP flows against the running application. Prefer narrower slices
 * when possible:
 * <ul>
 * <li>{@code @WebMvcTest} for controller/validation/ProblemDetail mapping.</li>
 * <li>{@code @DataJpaTest} for JPA queries/specifications.</li>
 * <li>{@code @ApplicationModuleTest} for Spring Modulith module slices.</li>
 * </ul>
 *
 * <p>
 * Isolation: RANDOM_PORT tests execute HTTP requests in the server thread/transaction, so
 * {@code @Transactional} on the test class does not roll back server-side commits. Use
 * deterministic test data or explicit cleanup (TRUNCATE/{@code @Sql} AFTER_TEST_METHOD).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
public abstract class BaseIT {

	@Autowired
	protected Environment environment;

	protected String baseUrl() {
		return "http://localhost:" + environment.getProperty("local.server.port");
	}

	protected HttpClient httpClient() {
		return HttpClient.newHttpClient();
	}

}
