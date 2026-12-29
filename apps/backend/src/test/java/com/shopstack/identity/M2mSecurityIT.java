package com.shopstack.identity;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

@SpringBootTest(properties = "shopstack.mcp.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("M2M Security IT")
class M2mSecurityIT {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("anonymous MCP request is rejected with 401")
	void mcp_anonymous_returns401() throws Exception {
		mockMvc.perform(get("/mcp").accept("application/json")).andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("M2M token with read scope can access MCP")
	void mcp_m2mReadScope_isAuthorized() throws Exception {
		mockMvc
			.perform(get("/mcp").accept("application/json")
				.with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_shopstack.read"))
					.jwt(jwt -> jwt.subject("m2m-client").claim("scope", "shopstack.read"))))
			.andExpect(result -> {
				int status = result.getResponse().getStatus();
				if (status == 401 || status == 403) {
					throw new AssertionError("Expected M2M read scope to be authorized, got HTTP " + status);
				}
			});
	}

	@Test
	@DisplayName("M2M token without required scope is forbidden on MCP")
	void mcp_m2mWithoutScope_returns403() throws Exception {
		mockMvc
			.perform(get("/mcp").accept("application/json")
				.with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_other.scope"))
					.jwt(jwt -> jwt.subject("m2m-client").claim("scope", "other.scope"))))
			.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("existing user role still works for MCP")
	void mcp_userRole_stillWorks() throws Exception {
		mockMvc
			.perform(get("/mcp").accept("application/json")
				.with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))
					.jwt(jwt -> jwt.subject("11111111-1111-1111-1111-111111111111").claim("role", "USER"))))
			.andExpect(result -> {
				int status = result.getResponse().getStatus();
				if (status == 401 || status == 403) {
					throw new AssertionError("Expected user role to remain authorized, got HTTP " + status);
				}
			});
	}

	@Test
	@DisplayName("malformed bearer token is rejected with 401")
	void malformedBearer_returns401() throws Exception {
		mockMvc.perform(get("/api/orders").header("Authorization", "Bearer not-a-jwt"))
			.andExpect(status().isUnauthorized());
	}

}
