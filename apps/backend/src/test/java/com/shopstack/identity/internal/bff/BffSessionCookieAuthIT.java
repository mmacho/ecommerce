package com.shopstack.identity.internal.bff;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.domain.WebSession;
import com.shopstack.identity.internal.domain.WebSessionRepository;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("BFF session cookie auth")
class BffSessionCookieAuthIT {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository users;

	@Autowired
	private WebSessionRepository sessions;

	@Autowired
	private BffProperties bffProperties;

	@Test
	@DisplayName("authenticates /api/auth/me with a real session cookie")
	void meWithSessionCookie_returnsProfile() throws Exception {
		UserAccount user = users.save(new UserAccount("bff-it@shopstack.dev", "hash", "BFF IT User", UserRole.USER));
		WebSession session = sessions.save(
				new WebSession(user.getId(), Instant.now(), Instant.now().plusSeconds(3600), "127.0.0.1", "it-agent"));

		MvcResult result = mockMvc
			.perform(get("/api/auth/me").cookie(new Cookie(bffProperties.cookieName(), session.getId().toString())))
			.andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(200);
		assertThat(result.getResponse().getContentAsString()).contains("bff-it@shopstack.dev");
	}

	@Test
	@DisplayName("rejects /api/auth/me with invalid session cookie")
	void meWithInvalidSessionCookie_returns401() throws Exception {
		MvcResult result = mockMvc
			.perform(get("/api/auth/me").cookie(new Cookie(bffProperties.cookieName(), "not-a-valid-session-id")))
			.andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(401);
	}

	@Test
	@DisplayName("rejects /api/auth/me with expired session cookie")
	void meWithExpiredSessionCookie_returns401() throws Exception {
		UserAccount user = users
			.save(new UserAccount("bff-expired@shopstack.dev", "hash", "BFF Expired User", UserRole.USER));
		WebSession session = sessions.save(new WebSession(user.getId(), Instant.now().minusSeconds(7200),
				Instant.now().minusSeconds(3600), "127.0.0.1", "it-agent"));

		MvcResult result = mockMvc
			.perform(get("/api/auth/me").cookie(new Cookie(bffProperties.cookieName(), session.getId().toString())))
			.andReturn();

		assertThat(result.getResponse().getStatus()).isEqualTo(401);
	}

	@Test
	@DisplayName("parallel session-cookie requests do not fail with optimistic locking")
	void parallelRequests_withSameSessionCookie_allSucceed() throws Exception {
		UserAccount user = users
			.save(new UserAccount("bff-race@shopstack.dev", "hash", "BFF Race User", UserRole.USER));
		WebSession session = sessions.save(
				new WebSession(user.getId(), Instant.now(), Instant.now().plusSeconds(3600), "127.0.0.1", "it-agent"));

		ExecutorService executor = Executors.newFixedThreadPool(6);
		try {
			List<Callable<Integer>> tasks = new ArrayList<>();
			for (int i = 0; i < 12; i++) {
				tasks.add(() -> mockMvc
					.perform(get("/api/auth/me")
						.cookie(new Cookie(bffProperties.cookieName(), session.getId().toString())))
					.andReturn()
					.getResponse()
					.getStatus());
			}
			List<Future<Integer>> futures = executor.invokeAll(tasks);
			executor.shutdown();
			assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

			List<Integer> statuses = new ArrayList<>();
			for (Future<Integer> future : futures) {
				statuses.add(future.get(10, TimeUnit.SECONDS));
			}
			assertThat(statuses).hasSize(12).containsOnly(200);
		}
		finally {
			executor.shutdownNow();
		}
	}

}
