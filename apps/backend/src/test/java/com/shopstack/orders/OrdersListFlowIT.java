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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("Orders List Flow IT (behavior harness)")
class OrdersListFlowIT extends BaseIT {

	private static final String PRODUCT_ID = "aaaaaaaa-0000-0000-0000-000000000001";

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void listOrders_enforcesAuthenticationAndOwnerScoping() throws Exception {
		String owner = register("orders-list-owner");
		String other = register("orders-list-other");

		String ownerOrderId = createOrder(owner);
		String otherOrderId = createOrder(other);

		HttpResponse<String> unauth = get("/api/orders", null);
		assertEquals(401, unauth.statusCode(), unauth.body());

		HttpResponse<String> ownerList = get("/api/orders", owner);
		assertEquals(200, ownerList.statusCode(), ownerList.body());
		List<String> ownerIds = JsonPath.read(ownerList.body(), "$.content[*].id");
		assertThat(ownerIds).contains(ownerOrderId);
		assertThat(ownerIds).doesNotContain(otherOrderId);

		HttpResponse<String> otherList = get("/api/orders", other);
		assertEquals(200, otherList.statusCode(), otherList.body());
		List<String> otherIds = JsonPath.read(otherList.body(), "$.content[*].id");
		assertThat(otherIds).contains(otherOrderId);
		assertThat(otherIds).doesNotContain(ownerOrderId);
	}

	private String createOrder(String token) throws Exception {
		HttpResponse<String> created = send("POST", "/api/orders", """
				{"items":[{"productId":"%s","quantity":1}]}
				""".formatted(PRODUCT_ID), token, Map.of("Idempotency-Key", UUID.randomUUID().toString()));
		assertEquals(201, created.statusCode(), created.body());
		return JsonPath.read(created.body(), "$.id");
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

}
