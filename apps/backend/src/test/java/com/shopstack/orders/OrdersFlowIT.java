package com.shopstack.orders;

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.BaseIT;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Black-box integration test of the checkout saga: HTTP + real PostgreSQL + async domain
 * events.
 *
 * <p>
 * It deliberately uses plain {@link HttpClient} instead of a framework-specific client so
 * the test reads like a real consumer of the API.
 */
@DisplayName("Orders Flow IT")
class OrdersFlowIT extends BaseIT {

	private static final String APPROVED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000001";

	private static final String DECLINED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000002";

	private static final String TIMEOUT_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000003";

	private static final String CONTENDED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000005";

	private static final String VALID_CARD = "4242424242424242";

	private final HttpClient client = HttpClient.newHttpClient();

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void approvedPaymentMarksOrderPaidKeepsStockAndNotifies() throws Exception {

		String token = register();
		int initialStock = stockOf(APPROVED_PRODUCT);

		addToCart(token, APPROVED_PRODUCT, 2);

		String key = UUID.randomUUID().toString();
		HttpResponse<String> created = placeOrder(token, key, APPROVED_PRODUCT, 2);
		assertEquals(201, created.statusCode(), created.body());

		String orderId = JsonPath.read(created.body(), "$.id");
		String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");

		// Idempotent replay: same key, same order, no double reservation.
		HttpResponse<String> replay = placeOrder(token, key, APPROVED_PRODUCT, 2);
		assertEquals(orderId, JsonPath.read(replay.body(), "$.id"));
		assertEquals(initialStock - 2, stockOf(APPROVED_PRODUCT));

		HttpResponse<String> payment = simulate(token, paymentId, "APPROVED");
		assertEquals(200, payment.statusCode(), payment.body());

		await().atMost(ofSeconds(10))
			.untilAsserted(
					() -> assertEquals("PAID", JsonPath.read(get("/api/orders/" + orderId, token).body(), "$.status")));

		await().atMost(ofSeconds(10))
			.untilAsserted(() -> assertThat(get("/api/notifications", token).body()).contains("PAYMENT_SUCCEEDED"));

		// A successful sale keeps the reservation.
		assertEquals(initialStock - 2, stockOf(APPROVED_PRODUCT));
	}

	@Test
	void declinedPaymentFailsOrderAndReleasesStock() throws Exception {

		String token = register();
		int initialStock = stockOf(DECLINED_PRODUCT);

		HttpResponse<String> created = placeOrder(token, UUID.randomUUID().toString(), DECLINED_PRODUCT, 3);
		assertEquals(201, created.statusCode(), created.body());
		String orderId = JsonPath.read(created.body(), "$.id");
		String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");

		await().atMost(ofSeconds(5)).untilAsserted(() -> assertEquals(initialStock - 3, stockOf(DECLINED_PRODUCT)));

		assertEquals(200, simulate(token, paymentId, "DECLINED").statusCode());

		await().atMost(ofSeconds(10))
			.untilAsserted(() -> assertEquals("PAYMENT_FAILED",
					JsonPath.read(get("/api/orders/" + orderId, token).body(), "$.status")));

		// Compensating transaction restored the reservation.
		await().atMost(ofSeconds(10)).untilAsserted(() -> assertEquals(initialStock, stockOf(DECLINED_PRODUCT)));

		await().atMost(ofSeconds(10))
			.untilAsserted(() -> assertThat(get("/api/notifications", token).body()).contains("PAYMENT_FAILED"));
	}

	@Test
	void gatewayTimeoutIsReportedAsFailureAndReleasesStock() throws Exception {

		String token = register();
		int initialStock = stockOf(TIMEOUT_PRODUCT);

		HttpResponse<String> created = placeOrder(token, UUID.randomUUID().toString(), TIMEOUT_PRODUCT, 1);
		String orderId = JsonPath.read(created.body(), "$.id");
		String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");

		assertEquals(200, simulate(token, paymentId, "TIMEOUT").statusCode());

		await().atMost(ofSeconds(10)).untilAsserted(() -> {
			String order = get("/api/orders/" + orderId, token).body();
			assertEquals("PAYMENT_FAILED", JsonPath.read(order, "$.status"));
			assertThat((String) JsonPath.read(order, "$.failureReason")).contains("GATEWAY_ERROR");
		});

		await().atMost(ofSeconds(10)).untilAsserted(() -> assertEquals(initialStock, stockOf(TIMEOUT_PRODUCT)));
	}

	@Test
	void concurrentCheckoutsCannotOversell() throws Exception {

		String token = register();
		jdbc.update("update catalog.products set stock = 1 where id = ?::uuid", CONTENDED_PRODUCT);

		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Integer>> futures = List.of(pool.submit(checkoutTask(token, ready, start)),
					pool.submit(checkoutTask(token, ready, start)));

			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			List<Integer> statuses = List.of(futures.get(0).get(60, TimeUnit.SECONDS),
					futures.get(1).get(60, TimeUnit.SECONDS));

			assertThat(statuses).hasSize(2);
			assertThat(statuses).contains(201);
			assertThat(statuses).containsAnyOf(409, 412);
			assertEquals(0, stockOf(CONTENDED_PRODUCT), "Exactly one unit was sold");
		}
		finally {
			pool.shutdownNow();
		}
	}

	private Callable<Integer> checkoutTask(String token, CountDownLatch ready, CountDownLatch start) {

		return () -> {
			ready.countDown();
			start.await();
			return placeOrder(token, UUID.randomUUID().toString(), CONTENDED_PRODUCT, 1).statusCode();
		};
	}

	@Test
	void concurrentCancelsApplyOnce() throws Exception {

		String token = register();
		jdbc.update("update catalog.products set stock = 5 where id = ?::uuid", CONTENDED_PRODUCT);
		int initialStock = stockOf(CONTENDED_PRODUCT);

		addToCart(token, CONTENDED_PRODUCT, 1);
		HttpResponse<String> created = placeOrder(token, UUID.randomUUID().toString(), CONTENDED_PRODUCT, 1);
		assertEquals(201, created.statusCode(), created.body());
		String orderId = JsonPath.read(created.body(), "$.id");

		HttpResponse<String> current = get("/api/orders/" + orderId, token);
		assertEquals(200, current.statusCode(), current.body());
		String version = JsonPath.read(current.body(), "$.version").toString();

		ExecutorService pool = Executors.newFixedThreadPool(2);
		CountDownLatch ready = new CountDownLatch(2);
		CountDownLatch start = new CountDownLatch(1);
		try {
			List<Future<Integer>> futures = List.of(pool.submit(cancelTask(token, orderId, version, ready, start)),
					pool.submit(cancelTask(token, orderId, version, ready, start)));

			assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
			start.countDown();

			List<Integer> statuses = List.of(futures.get(0).get(60, TimeUnit.SECONDS),
					futures.get(1).get(60, TimeUnit.SECONDS));

			assertThat(statuses).containsExactlyInAnyOrder(200, 412);

			HttpResponse<String> order = get("/api/orders/" + orderId, token);
			assertEquals(200, order.statusCode(), order.body());
			assertEquals("CANCELLED", JsonPath.read(order.body(), "$.status"));
			assertEquals(initialStock, stockOf(CONTENDED_PRODUCT), "Stock released exactly once");
		}
		finally {
			pool.shutdownNow();
		}
	}

	private Callable<Integer> cancelTask(String token, String orderId, String version, CountDownLatch ready,
			CountDownLatch start) {

		return () -> {
			ready.countDown();
			start.await();
			return cancelOrder(token, orderId, version).statusCode();
		};
	}

	// ------------------------------------------------------------------
	// helpers

	private String register() {
		String email = "student-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test Student", UserRole.USER));
		return jwtService.issueAccessToken(user);
	}

	private void addToCart(String token, String productId, int quantity) throws Exception {

		HttpResponse<String> response = send("POST", "/api/cart/items", """
				{"productId":"%s","quantity":%d}
				""".formatted(productId, quantity), token, Map.of());
		assertEquals(200, response.statusCode(), response.body());
	}

	private HttpResponse<String> placeOrder(String token, String idempotencyKey, String productId, int quantity)
			throws Exception {

		return send("POST", "/api/orders", """
				{"items":[{"productId":"%s","quantity":%d}]}
				""".formatted(productId, quantity), token, Map.of("Idempotency-Key", idempotencyKey));
	}

	private HttpResponse<String> simulate(String token, String paymentId, String scenario) throws Exception {

		HttpResponse<String> current = get("/api/payments/" + paymentId, token);
		assertEquals(200, current.statusCode(), current.body());
		Object version = JsonPath.read(current.body(), "$.version");
		return send("POST", "/api/payments/" + paymentId + "/simulate", """
				{"cardNumber":"%s","scenario":"%s"}
				""".formatted(VALID_CARD, scenario), token, Map.of("If-Match", "\"" + version + "\""));
	}

	private HttpResponse<String> cancelOrder(String token, String orderId, String version) throws Exception {

		return send("POST", "/api/orders/" + orderId + "/cancel", null, token,
				Map.of("If-Match", "\"" + version + "\""));
	}

	private HttpResponse<String> get(String path, @Nullable String token) throws Exception {

		return send("GET", path, null, token, Map.of());
	}

	private int stockOf(String productId) throws Exception {

		HttpResponse<String> response = get("/api/products/" + productId, null);
		assertEquals(200, response.statusCode(), response.body());
		return JsonPath.read(response.body(), "$.stock");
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
		return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

	@Test
	void userCannotReadAnotherUsersOrder() throws Exception {

		String owner = register();
		HttpResponse<String> created = placeOrder(owner, UUID.randomUUID().toString(), APPROVED_PRODUCT, 1);
		assertEquals(201, created.statusCode(), created.body());
		String orderId = JsonPath.read(created.body(), "$.id");

		String other = register();
		HttpResponse<String> response = get("/api/orders/" + orderId, other);

		// BOLA/no-existence-oracle: missing and foreign resources look the same.
		assertEquals(404, response.statusCode(), response.body());
	}

	@Test
	void cancelOrder_enforcesOwnershipPreconditionsAndState() throws Exception {
		String owner = register();
		String other = register();

		HttpResponse<String> created = placeOrder(owner, UUID.randomUUID().toString(), APPROVED_PRODUCT, 1);
		assertEquals(201, created.statusCode(), created.body());
		String orderId = JsonPath.read(created.body(), "$.id");

		HttpResponse<String> current = get("/api/orders/" + orderId, owner);
		assertEquals(200, current.statusCode(), current.body());
		String version = JsonPath.read(current.body(), "$.version").toString();

		HttpResponse<String> otherCancel = cancelOrder(other, orderId, version);
		assertEquals(404, otherCancel.statusCode(), otherCancel.body());

		HttpResponse<String> missingIfMatch = send("POST", "/api/orders/" + orderId + "/cancel", null, owner, Map.of());
		assertEquals(428, missingIfMatch.statusCode(), missingIfMatch.body());

		HttpResponse<String> malformedIfMatch = send("POST", "/api/orders/" + orderId + "/cancel", null, owner,
				Map.of("If-Match", "bad"));
		assertEquals(400, malformedIfMatch.statusCode(), malformedIfMatch.body());

		HttpResponse<String> stale = cancelOrder(owner, orderId, "999");
		assertEquals(412, stale.statusCode(), stale.body());

		HttpResponse<String> cancelled = cancelOrder(owner, orderId, version);
		assertEquals(200, cancelled.statusCode(), cancelled.body());
		assertEquals("CANCELLED", JsonPath.read(cancelled.body(), "$.status"));

		HttpResponse<String> cancelledAgain = cancelOrder(owner, orderId,
				JsonPath.read(cancelled.body(), "$.version").toString());
		assertEquals(409, cancelledAgain.statusCode(), cancelledAgain.body());
	}

}
