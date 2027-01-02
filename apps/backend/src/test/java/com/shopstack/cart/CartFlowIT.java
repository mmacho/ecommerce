package com.shopstack.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.BaseIT;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import java.math.BigDecimal;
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

@DisplayName("Cart Flow IT (behavior harness)")
class CartFlowIT extends BaseIT {

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void cartFlow_enforcesAuthPreconditionsVersioningAndIsolation() throws Exception {
		UUID productId = UUID.fromString("00000000-0000-7000-8000-00000000c001");
		UUID limitedProductId = UUID.fromString("00000000-0000-7000-8000-00000000c002");
		ensureProduct(productId, "Cart Harness Keyboard", new BigDecimal("99.90"), 10);
		ensureProduct(limitedProductId, "Cart Harness Mouse", new BigDecimal("25.00"), 1);

		HttpResponse<String> anonymous = get("/api/cart", null);
		assertEquals(401, anonymous.statusCode(), anonymous.body());

		String userA = register("cart-a");
		String userB = register("cart-b");

		HttpResponse<String> initial = get("/api/cart", userA);
		assertEquals(200, initial.statusCode(), initial.body());
		assertThat(initial.headers().firstValue("ETag")).isPresent();
		assertEquals(0, ((Number) JsonPath.read(initial.body(), "$.itemCount")).intValue());

		HttpResponse<String> add = send("POST", "/api/cart/items", """
				{"productId":"%s","quantity":1}
				""".formatted(productId), userA, Map.of());
		assertEquals(200, add.statusCode(), add.body());
		assertEquals(1, ((Number) JsonPath.read(add.body(), "$.itemCount")).intValue());
		String version = JsonPath.read(add.body(), "$.version").toString();
		String etag = "\"" + version + "\"";

		HttpResponse<String> missingIfMatch = send("PATCH", "/api/cart/items/" + productId, """
				{"quantity":2}
				""", userA, Map.of());
		assertEquals(428, missingIfMatch.statusCode(), missingIfMatch.body());
		assertEquals("precondition-required", JsonPath.read(missingIfMatch.body(), "$.code"));

		HttpResponse<String> malformedIfMatch = send("PATCH", "/api/cart/items/" + productId, """
				{"quantity":2}
				""", userA, Map.of("If-Match", "not-an-etag"));
		assertEquals(400, malformedIfMatch.statusCode(), malformedIfMatch.body());

		HttpResponse<String> changed = send("PATCH", "/api/cart/items/" + productId, """
				{"quantity":2}
				""", userA, Map.of("If-Match", etag));
		assertEquals(200, changed.statusCode(), changed.body());
		assertEquals(2, ((Number) JsonPath.read(changed.body(), "$.itemCount")).intValue());
		String freshVersion = JsonPath.read(changed.body(), "$.version").toString();
		String freshEtag = "\"" + freshVersion + "\"";

		HttpResponse<String> stale = send("PATCH", "/api/cart/items/" + productId, """
				{"quantity":3}
				""", userA, Map.of("If-Match", etag));
		assertEquals(412, stale.statusCode(), stale.body());
		assertEquals("precondition-failed", JsonPath.read(stale.body(), "$.code"));

		HttpResponse<String> addLimited = send("POST", "/api/cart/items", """
				{"productId":"%s","quantity":1}
				""".formatted(limitedProductId), userA, Map.of());
		assertEquals(200, addLimited.statusCode(), addLimited.body());
		String limitedVersion = JsonPath.read(addLimited.body(), "$.version").toString();

		HttpResponse<String> stockConflict = send("PATCH", "/api/cart/items/" + limitedProductId, """
				{"quantity":5}
				""", userA, Map.of("If-Match", "\"" + limitedVersion + "\""));
		assertEquals(409, stockConflict.statusCode(), stockConflict.body());

		HttpResponse<String> cartB = get("/api/cart", userB);
		assertEquals(200, cartB.statusCode(), cartB.body());
		assertEquals(0, ((Number) JsonPath.read(cartB.body(), "$.itemCount")).intValue());
		assertThat((String) JsonPath.read(cartB.body(), "$.items").toString()).doesNotContain(productId.toString());

		HttpResponse<String> cartA = get("/api/cart", userA);
		assertEquals(200, cartA.statusCode(), cartA.body());
		assertEquals(3, ((Number) JsonPath.read(cartA.body(), "$.itemCount")).intValue());
		assertThat(freshEtag).isNotEqualTo(etag);
	}

	@Test
	void placeOrder_requiresIdempotencyKey() throws Exception {
		String token = register("checkout-key");
		HttpResponse<String> response = send("POST", "/api/orders", """
				{"items":[{"productId":"%s","quantity":1}]}
				""".formatted("aaaaaaaa-0000-0000-0000-000000000001"), token, Map.of());

		assertEquals(400, response.statusCode(), response.body());
	}

	private String register(String prefix) {
		String email = prefix + "-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test User", UserRole.USER));
		return jwtService.issueAccessToken(user);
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

	private void ensureProduct(UUID productId, String name, BigDecimal price, int stock) {
		UUID categoryId = UUID.fromString("00000000-0000-7000-8000-0000000000c1");
		jdbc.update(
				"insert into catalog.categories (id, slug, name, version, created_at, updated_at) values (?,?,?,?,now(),now()) on conflict (id) do nothing",
				categoryId, "harness-cart-cat", "Harness Cart Cat", 0L);
		jdbc.update(
				"insert into catalog.products (id, name, slug, description, price, stock, category_id, active, version, created_at, updated_at) values (?,?,?,?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				productId, name, "slug-" + productId, "desc", price, stock, categoryId, true, 0L);
	}

}
