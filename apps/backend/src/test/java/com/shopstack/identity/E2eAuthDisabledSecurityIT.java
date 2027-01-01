package com.shopstack.identity;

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

@SpringBootTest(properties = "shopstack.e2e.auth.enabled=false")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("E2E auth disabled security IT")
class E2eAuthDisabledSecurityIT {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("does not expose e2e token endpoint when feature is disabled")
	void issueToken_isNotPublicWhenDisabled() throws Exception {
		String body = """
				{"email":"e2e-user@shopstack.local","displayName":"E2E User","role":"USER"}""";

		mockMvc.perform(post("/api/e2e/auth/token").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isUnauthorized());
	}

}
