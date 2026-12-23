package com.shopstack.orders;

import static java.time.Duration.ofSeconds;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.TestcontainersConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Black-box integration test of the checkout saga: HTTP + real PostgreSQL + async domain events.
 *
 * <p>It deliberately uses plain {@link HttpClient} instead of a framework-specific client so the
 * test reads like a real consumer of the API.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class OrdersFlowTests {

  private static final String APPROVED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000001";
  private static final String DECLINED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000002";
  private static final String TIMEOUT_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000003";
  private static final String CONTENDED_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000005";
  private static final String VALID_CARD = "4242424242424242";

  private final HttpClient client = HttpClient.newHttpClient();

  @Autowired Environment environment;
  @Autowired JdbcTemplate jdbc;

  private String baseUrl;

  @BeforeEach
  void setUp() {
    baseUrl = "http://localhost:" + environment.getProperty("local.server.port");
  }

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

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() ->
            assertEquals(
                "PAID", JsonPath.read(get("/api/orders/" + orderId, token).body(), "$.status")));

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() ->
            assertThat(get("/api/notifications", token).body()).contains("PAYMENT_SUCCEEDED"));

    // A successful sale keeps the reservation.
    assertEquals(initialStock - 2, stockOf(APPROVED_PRODUCT));
  }

  @Test
  void declinedPaymentFailsOrderAndReleasesStock() throws Exception {
    String token = register();
    int initialStock = stockOf(DECLINED_PRODUCT);

    HttpResponse<String> created =
        placeOrder(token, UUID.randomUUID().toString(), DECLINED_PRODUCT, 3);
    assertEquals(201, created.statusCode(), created.body());
    String orderId = JsonPath.read(created.body(), "$.id");
    String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");

    await()
        .atMost(ofSeconds(5))
        .untilAsserted(() -> assertEquals(initialStock - 3, stockOf(DECLINED_PRODUCT)));

    assertEquals(200, simulate(token, paymentId, "DECLINED").statusCode());

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() ->
            assertEquals(
                "PAYMENT_FAILED",
                JsonPath.read(get("/api/orders/" + orderId, token).body(), "$.status")));

    // Compensating transaction restored the reservation.
    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() -> assertEquals(initialStock, stockOf(DECLINED_PRODUCT)));

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(
            () -> assertThat(get("/api/notifications", token).body()).contains("PAYMENT_FAILED"));
  }

  @Test
  void gatewayTimeoutIsReportedAsFailureAndReleasesStock() throws Exception {
    String token = register();
    int initialStock = stockOf(TIMEOUT_PRODUCT);

    HttpResponse<String> created =
        placeOrder(token, UUID.randomUUID().toString(), TIMEOUT_PRODUCT, 1);
    String orderId = JsonPath.read(created.body(), "$.id");
    String paymentId = JsonPath.read(created.body(), "$.paymentIntentId");

    assertEquals(200, simulate(token, paymentId, "TIMEOUT").statusCode());

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() -> {
          String order = get("/api/orders/" + orderId, token).body();
          assertEquals("PAYMENT_FAILED", JsonPath.read(order, "$.status"));
          assertThat((String) JsonPath.read(order, "$.failureReason")).contains("GATEWAY_ERROR");
        });

    await()
        .atMost(ofSeconds(10))
        .untilAsserted(() -> assertEquals(initialStock, stockOf(TIMEOUT_PRODUCT)));
  }

  @Test
  void concurrentCheckoutsCannotOversell() throws Exception {
    String token = register();
    jdbc.update("update products set stock = 1 where id = ?::uuid", CONTENDED_PRODUCT);

    ExecutorService pool = Executors.newFixedThreadPool(2);
    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);
    try {
      List<Future<Integer>> futures =
          List.of(
              pool.submit(checkoutTask(token, ready, start)),
              pool.submit(checkoutTask(token, ready, start)));

      assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
      start.countDown();

      List<Integer> statuses =
          List.of(
              futures.get(0).get(60, TimeUnit.SECONDS), futures.get(1).get(60, TimeUnit.SECONDS));

      assertThat(statuses).containsExactlyInAnyOrder(201, 409);
      assertEquals(0, stockOf(CONTENDED_PRODUCT), "Exactly one unit was sold");
    } finally {
      pool.shutdownNow();
    }
  }

  private java.util.concurrent.Callable<Integer> checkoutTask(
      String token, CountDownLatch ready, CountDownLatch start) {
    return () -> {
      ready.countDown();
      start.await();
      return placeOrder(token, UUID.randomUUID().toString(), CONTENDED_PRODUCT, 1).statusCode();
    };
  }

  // ------------------------------------------------------------------ helpers

  private String register() throws Exception {
    String email = "student-" + UUID.randomUUID() + "@example.com";
    HttpResponse<String> response =
        send(
            "POST",
            "/api/auth/register",
            """
            {"email":"%s","password":"Secret123!","displayName":"Test Student"}
            """
                .formatted(email),
            null,
            Map.of());
    assertEquals(201, response.statusCode(), response.body());
    return JsonPath.read(response.body(), "$.accessToken");
  }

  private void addToCart(String token, String productId, int quantity) throws Exception {
    HttpResponse<String> response =
        send(
            "POST",
            "/api/cart/items",
            """
            {"productId":"%s","quantity":%d}
            """
                .formatted(productId, quantity),
            token,
            Map.of());
    assertEquals(200, response.statusCode(), response.body());
  }

  private HttpResponse<String> placeOrder(
      String token, String idempotencyKey, String productId, int quantity) throws Exception {
    return send(
        "POST",
        "/api/orders",
        """
        {"items":[{"productId":"%s","quantity":%d}]}
        """
            .formatted(productId, quantity),
        token,
        Map.of("Idempotency-Key", idempotencyKey));
  }

  private HttpResponse<String> simulate(String token, String paymentId, String scenario)
      throws Exception {
    return send(
        "POST",
        "/api/payments/" + paymentId + "/simulate",
        """
        {"cardNumber":"%s","scenario":"%s"}
        """
            .formatted(VALID_CARD, scenario),
        token,
        Map.of());
  }

  private HttpResponse<String> get(String path, String token) throws Exception {
    return send("GET", path, null, token, Map.of());
  }

  private int stockOf(String productId) throws Exception {
    HttpResponse<String> response = get("/api/products/" + productId, null);
    assertEquals(200, response.statusCode(), response.body());
    return JsonPath.read(response.body(), "$.stock");
  }

  private HttpResponse<String> send(
      String method, String path, String body, String token, Map<String, String> extraHeaders)
      throws Exception {
    HttpRequest.Builder builder =
        HttpRequest.newBuilder(URI.create(baseUrl + path))
            .header("Content-Type", "application/json");
    if (token != null) {
      builder.header("Authorization", "Bearer " + token);
    }
    extraHeaders.forEach(builder::header);
    builder.method(
        method,
        body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body));
    return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
  }
}
