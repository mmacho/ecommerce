package com.shopstack.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.TestcontainersConfiguration;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("BFF CSRF protection IT")
class BffCsrfProtectionIT {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BffProperties bffProperties;

	@Test
	@DisplayName("rejects state-changing cookie-auth request without CSRF token")
	void cookieSession_withoutCsrf_returnsForbidden() throws Exception {
		mockMvc
			.perform(post("/api/cart/items").cookie(new Cookie(bffProperties.cookieName(), "session-id"))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"productId\":\"00000000-0000-0000-0000-000000000001\",\"qty\":1}"))
			.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("rejects state-changing cookie-auth request with mismatched CSRF token")
	void cookieSession_mismatchedCsrf_returnsForbidden() throws Exception {
		mockMvc
			.perform(post("/api/cart/items").cookie(new Cookie(bffProperties.cookieName(), "session-id"))
				.cookie(new Cookie("XSRF-TOKEN", "cookie-token"))
				.header("X-XSRF-TOKEN", "different-token")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"productId\":\"00000000-0000-0000-0000-000000000001\",\"qty\":1}"))
			.andExpect(status().isForbidden());
	}

}
