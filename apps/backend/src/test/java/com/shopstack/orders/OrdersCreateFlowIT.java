package com.shopstack.orders;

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

@DisplayName("Orders Create Flow IT (behavior harness)")
class OrdersCreateFlowIT extends BaseIT {

	private static final String IN_STOCK_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000006";

	private static final String OUT_OF_STOCK_PRODUCT = "aaaaaaaa-0000-0000-0000-000000000004";

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void createOrder_enforcesAuthContractAndBusinessConflicts() throws Exception {
		String owner = register("order-owner");
		String other = register("order-other");
		jdbc.update("update catalog.products set stock = 10 where id = ?::uuid", IN_STOCK_PRODUCT);

		HttpResponse<String> unauth = postOrder(null, UUID.randomUUID().toString(), orderBody(IN_STOCK_PRODUCT, 1));
		assertEquals(401, unauth.statusCode(), unauth.body());

		HttpResponse<String> missingIdempotency = send("POST", "/api/orders", orderBody(IN_STOCK_PRODUCT, 1), owner,
				Map.of());
		assertEquals(400, missingIdempotency.statusCode(), missingIdempotency.body());

		HttpResponse<String> emptyItems = postOrder(owner, UUID.randomUUID().toString(), """
				{"items":[]}
				""");
		assertEquals(400, emptyItems.statusCode(), emptyItems.body());

		HttpResponse<String> invalidQuantity = postOrder(owner, UUID.randomUUID().toString(), """
				{"items":[{"productId":"%s","quantity":0}]}
				""".formatted(IN_STOCK_PRODUCT));
		assertEquals(400, invalidQuantity.statusCode(), invalidQuantity.body());

		HttpResponse<String> unknownProduct = postOrder(owner, UUID.randomUUID().toString(),
				orderBody(UUID.randomUUID().toString(), 1));
		assertEquals(404, unknownProduct.statusCode(), unknownProduct.body());

		jdbc.update("update catalog.products set stock = 0 where id = ?::uuid", OUT_OF_STOCK_PRODUCT);
		HttpResponse<String> insufficientStock = postOrder(owner, UUID.randomUUID().toString(),
				orderBody(OUT_OF_STOCK_PRODUCT, 1));
		assertEquals(409, insufficientStock.statusCode(), insufficientStock.body());

		String sharedKey = UUID.randomUUID().toString();
		HttpResponse<String> created = postOrder(owner, sharedKey, orderBody(IN_STOCK_PRODUCT, 1));
		assertEquals(201, created.statusCode(), created.body());
		String ownerOrderId = JsonPath.read(created.body(), "$.id");
		assertThat(ownerOrderId).isNotBlank();

		HttpResponse<String> reusedByOtherUser = postOrder(other, sharedKey, orderBody(IN_STOCK_PRODUCT, 1));
		assertEquals(409, reusedByOtherUser.statusCode(), reusedByOtherUser.body());

		HttpResponse<String> ownerOrder = get("/api/orders/" + ownerOrderId, owner);
		assertEquals(200, ownerOrder.statusCode(), ownerOrder.body());
		assertThat(JsonPath.<String>read(ownerOrder.body(), "$.id")).isEqualTo(ownerOrderId);
	}

	private String register(String prefix) {
		String email = prefix + "-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test User", UserRole.USER));
		return jwtService.issueAccessToken(user);
	}

	private static String orderBody(String productId, int quantity) {
		return """
				{"items":[{"productId":"%s","quantity":%d}]}
				""".formatted(productId, quantity);
	}

	private HttpResponse<String> postOrder(@Nullable String token, String idempotencyKey, String body)
			throws Exception {
		return send("POST", "/api/orders", body, token, Map.of("Idempotency-Key", idempotencyKey));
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
