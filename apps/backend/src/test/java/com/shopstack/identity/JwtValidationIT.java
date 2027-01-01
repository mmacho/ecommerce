package com.shopstack.identity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.shopstack.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@DisplayName("JWT validation (negative cases)")
class JwtValidationIT {

	private static final String TEST_SECRET = "test-only-secret-with-more-than-32-bytes!!";

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("rejects expired bearer token")
	void expiredToken_returns401() throws Exception {
		String token = signedToken(TEST_SECRET, Instant.now().minusSeconds(3600), "shopstack-api");
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("rejects token signed with wrong secret")
	void wrongSignature_returns401() throws Exception {
		String token = signedToken("wrong-secret-wrong-secret-wrong-secret-32!!", Instant.now().plusSeconds(300),
				"shopstack-api");
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("rejects token with wrong audience")
	void wrongAudience_returns401() throws Exception {
		String token = signedToken(TEST_SECRET, Instant.now().plusSeconds(300), "other-audience");
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("rejects malformed bearer token")
	void malformedToken_returns401() throws Exception {
		mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-jwt"))
			.andExpect(status().isUnauthorized());
	}

	private static String signedToken(String secret, Instant expiresAt, String audience) throws Exception {
		SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("11111111-1111-1111-1111-111111111111")
			.issuer("shopstack")
			.audience(audience)
			.issueTime(Date.from(Instant.now().minusSeconds(60)))
			.expirationTime(Date.from(expiresAt))
			.claim("role", "USER")
			.build();
		SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
		jwt.sign(new MACSigner(key));
		return jwt.serialize();
	}

}
