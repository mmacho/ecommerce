package com.shopstack.identity;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.TestcontainersConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("Get current user endpoint")
class GetCurrentUserIT {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("returns authenticated user profile")
	void me_returnsProfile() throws Exception {
		mockMvc
			.perform(get("/api/auth/me").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))
				.jwt(jwt -> jwt.subject("11111111-1111-1111-1111-111111111111")
					.claim("email", "user@shopstack.dev")
					.claim("name", "User Name")
					.claim("role", "USER"))))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("user@shopstack.dev"))
			.andExpect(jsonPath("$.displayName").value("User Name"))
			.andExpect(jsonPath("$.role").value("USER"));
	}

	@Test
	@DisplayName("anonymous me request is rejected")
	void me_anonymous_returns401() throws Exception {
		mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
	}

}
