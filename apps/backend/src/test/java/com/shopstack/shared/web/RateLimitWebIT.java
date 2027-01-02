package com.shopstack.shared.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.rate-limit.requests-per-minute=1")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("Rate limit web IT")
class RateLimitWebIT {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("returns 429 when sensitive endpoint exceeds configured limit")
	void sensitiveEndpoint_exceedsLimit_returns429() throws Exception {
		String body = """
				{"paymentIntentId":"00000000-0000-0000-0000-000000000001","status":"APPROVED","reason":"ok"}""";

		mockMvc.perform(post("/api/payments/webhook").header("X-Webhook-Secret", "wrong")
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));

		mockMvc
			.perform(post("/api/payments/webhook").header("X-Webhook-Secret", "wrong")
				.contentType(MediaType.APPLICATION_JSON)
				.content(body))
			.andExpect(status().isTooManyRequests());
	}

}
