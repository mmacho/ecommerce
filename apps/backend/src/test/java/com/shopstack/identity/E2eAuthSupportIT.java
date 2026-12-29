package com.shopstack.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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

@SpringBootTest(properties = "shopstack.e2e.auth.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("E2E auth support IT")
class E2eAuthSupportIT {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("issues a local JWT for e2e when enabled")
	void issueToken_createsUserAndReturnsJwt() throws Exception {
		String body = """
				{"email":"e2e-user@shopstack.local","displayName":"E2E User","role":"USER"}""";

		String response = mockMvc
			.perform(post("/api/e2e/auth/token").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.token").isString())
			.andExpect(jsonPath("$.user.email").value("e2e-user@shopstack.local"))
			.andReturn()
			.getResponse()
			.getContentAsString();

		assertThat(response).contains("token");
	}

}
