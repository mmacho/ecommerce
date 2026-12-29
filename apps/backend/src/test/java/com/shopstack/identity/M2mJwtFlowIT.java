package com.shopstack.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.shopstack.TestcontainersConfiguration;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = "shopstack.mcp.enabled=true")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("M2M JWT flow IT")
class M2mJwtFlowIT {

	private static HttpServer jwksServer;

	private static RSAKey rsaKey;

	private static String issuer;

	@Autowired
	private MockMvc mockMvc;

	@BeforeAll
	static void startJwks() throws Exception {
		ensureJwksServer();
	}

	@AfterAll
	static void stopJwks() {
		if (jwksServer != null) {
			jwksServer.stop(0);
		}
	}

	@DynamicPropertySource
	static void m2mProps(DynamicPropertyRegistry registry) {
		ensureJwksServer();
		registry.add("app.security.m2m.enabled", () -> "true");
		registry.add("app.security.m2m.issuer", () -> issuer);
		registry.add("app.security.m2m.audience", () -> "https://api.shopstack.local");
	}

	private static synchronized void ensureJwksServer() {
		if (jwksServer != null) {
			return;
		}
		try {
			rsaKey = new RSAKeyGenerator(2048).keyID("test-kid").generate();
			String jwks = "{\"keys\":[" + rsaKey.toPublicJWK().toJSONString() + "]}";
			jwksServer = HttpServer.create(new InetSocketAddress(0), 0);
			jwksServer.createContext("/jwks", exchange -> {
				byte[] body = jwks.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
			jwksServer.start();
			issuer = "http://localhost:" + jwksServer.getAddress().getPort();
			String discovery = "{\"issuer\":\"" + issuer + "\",\"jwks_uri\":\"" + issuer + "/jwks\"}";
			jwksServer.createContext("/.well-known/openid-configuration", exchange -> {
				byte[] body = discovery.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
				exchange.close();
			});
		}
		catch (Exception ex) {
			throw new RuntimeException("Failed to start JWKS test server", ex);
		}
	}

	@Test
	@DisplayName("real M2M Bearer token with read scope is authorized on MCP")
	void mcp_realM2mToken_readScope_authorized() throws Exception {
		String token = signedToken("shopstack.read", "https://api.shopstack.local", issuer,
				Instant.now().plusSeconds(300));

		MvcResult result = mockMvc
			.perform(get("/mcp").accept("application/json").header("Authorization", "Bearer " + token))
			.andReturn();
		int status = result.getResponse().getStatus();
		String body = result.getResponse().getContentAsString();
		String www = result.getResponse().getHeader("WWW-Authenticate");
		assertThat(status).as("body=%s www=%s", body, www).isNotIn(401, 403);
	}

	@Test
	@DisplayName("real M2M Bearer token without required scope is forbidden on MCP")
	void mcp_realM2mToken_missingScope_forbidden() throws Exception {
		String token = signedToken("other.scope", "https://api.shopstack.local", issuer,
				Instant.now().plusSeconds(300));

		mockMvc.perform(get("/mcp").accept("application/json").header("Authorization", "Bearer " + token))
			.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("expired M2M Bearer token is rejected")
	void mcp_expiredToken_unauthorized() throws Exception {
		String token = signedToken("shopstack.read", "https://api.shopstack.local", issuer,
				Instant.now().minusSeconds(10));

		mockMvc.perform(get("/mcp").accept("application/json").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("M2M Bearer token with wrong audience is rejected")
	void mcp_wrongAudience_unauthorized() throws Exception {
		String token = signedToken("shopstack.read", "https://wrong-audience", issuer, Instant.now().plusSeconds(300));

		mockMvc.perform(get("/mcp").accept("application/json").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("M2M Bearer token with wrong issuer is rejected")
	void mcp_wrongIssuer_unauthorized() throws Exception {
		String token = signedToken("shopstack.read", "https://api.shopstack.local", "http://localhost:9999",
				Instant.now().plusSeconds(300));

		mockMvc.perform(get("/mcp").accept("application/json").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("anonymous MCP request is rejected")
	void mcp_anonymous_unauthorized() throws Exception {
		mockMvc.perform(get("/mcp").accept("application/json")).andExpect(status().isUnauthorized());
	}

	private static String signedToken(String scope, String audience, String tokenIssuer, Instant expiresAt)
			throws Exception {
		JWTClaimsSet claims = new JWTClaimsSet.Builder().issuer(tokenIssuer)
			.subject("m2m-client")
			.audience(audience)
			.issueTime(Date.from(Instant.now().minusSeconds(10)))
			.expirationTime(Date.from(expiresAt))
			.claim("scope", scope)
			.claim("client_id", "bhif47j30zkbcm5vxt2yt")
			.build();
		JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-kid").type(JOSEObjectType.JWT).build();
		SignedJWT signed = new SignedJWT(header, claims);
		signed.sign(new RSASSASigner(rsaKey));
		return signed.serialize();
	}

}
