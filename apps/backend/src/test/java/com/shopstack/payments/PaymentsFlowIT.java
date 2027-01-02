package com.shopstack.payments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.BaseIT;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Payments Flow IT (behavior harness)")
class PaymentsFlowIT extends BaseIT {

	private static final String PRODUCT_ID = "aaaaaaaa-0000-0000-0000-000000000001";

	private static final String VALID_CARD = "4242424242424242";

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void paymentEndpoints_enforceOwnershipPreconditionsAndWebhookSecret() throws Exception {
		String owner = register("pay-owner");
		String other = register("pay-other");

		HttpResponse<String> created = placeOrder(owner, UUID.randomUUID().toString(), PRODUCT_ID, 1);
		assertEquals(201, created.statusCode(), created.body());
		String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");
		String paymentPath = "/api/payments/" + paymentId;

		HttpResponse<String> ownerGet = get(paymentPath, owner);
		assertEquals(200, ownerGet.statusCode(), ownerGet.body());
		String version = JsonPath.read(ownerGet.body(), "$.version").toString();
		String etag = "\"" + version + "\"";

		HttpResponse<String> otherGet = get(paymentPath, other);
		assertEquals(404, otherGet.statusCode(), otherGet.body());

		HttpResponse<String> missingIfMatch = simulate(owner, paymentId, "APPROVED", null);
		assertEquals(428, missingIfMatch.statusCode(), missingIfMatch.body());

		HttpResponse<String> malformedIfMatch = simulate(owner, paymentId, "APPROVED", "bad-etag");
		assertEquals(400, malformedIfMatch.statusCode(), malformedIfMatch.body());

		HttpResponse<String> stale = simulate(owner, paymentId, "APPROVED", "\"999\"");
		assertEquals(412, stale.statusCode(), stale.body());

		HttpResponse<String> otherSimulate = simulate(other, paymentId, "APPROVED", etag);
		assertEquals(404, otherSimulate.statusCode(), otherSimulate.body());

		HttpResponse<String> stillPending = get(paymentPath, owner);
		assertEquals(200, stillPending.statusCode(), stillPending.body());
		assertEquals("PENDING", JsonPath.read(stillPending.body(), "$.status"));

		HttpResponse<String> badWebhook = send("POST", "/api/payments/webhook", """
				{"paymentIntentId":"%s","status":"SUCCEEDED","reason":null}
				""".formatted(paymentId), null, Map.of("X-Webhook-Secret", "wrong-secret"));
		assertEquals(403, badWebhook.statusCode(), badWebhook.body());
		assertEquals("PENDING", JsonPath.read(get(paymentPath, owner).body(), "$.status"));

		HttpResponse<String> approved = simulate(owner, paymentId, "APPROVED", etag);
		assertEquals(200, approved.statusCode(), approved.body());
		assertEquals("SUCCEEDED", JsonPath.read(approved.body(), "$.status"));
		assertThat(approved.headers().firstValue("ETag")).isPresent();
	}

	private String register(String prefix) {
		String email = prefix + "-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test User", UserRole.USER));
		return jwtService.issueAccessToken(user);
	}

	private HttpResponse<String> placeOrder(String token, String idempotencyKey, String productId, int quantity)
			throws Exception {
		return send("POST", "/api/orders", """
				{"items":[{"productId":"%s","quantity":%d}]}
				""".formatted(productId, quantity), token, Map.of("Idempotency-Key", idempotencyKey));
	}

	private HttpResponse<String> simulate(String token, String paymentId, String scenario, @Nullable String ifMatch)
			throws Exception {
		Map<String, String> headers = ifMatch == null ? Map.of() : Map.of("If-Match", ifMatch);
		return send("POST", "/api/payments/" + paymentId + "/simulate", """
				{"cardNumber":"%s","scenario":"%s"}
				""".formatted(VALID_CARD, scenario), token, headers);
	}

	private HttpResponse<String> get(String path, @Nullable String token) throws Exception {
		return send("GET", path, null, token, Map.of());
	}

	private HttpResponse<String> send(String method, String path, @Nullable String body, @Nullable String token,
			Map<String, String> extraHeaders) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
			.header("Content-Type", "application/json");
		if (token != null) {
			builder.header("Authorization", "Bearer " + token);
		}
		extraHeaders.forEach(builder::header);
		builder.method(method,
				body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
		return httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

}
