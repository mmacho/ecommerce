package com.shopstack.catalog;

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

@DisplayName("Catalog Admin RBAC Flow IT (behavior harness)")
class CatalogAdminRbacFlowIT extends BaseIT {

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void catalogMutations_enforceRbacAndVersionedPreconditions() throws Exception {
		String user = register("catalog-user", UserRole.USER);
		String admin = register("catalog-admin", UserRole.ADMIN);

		String slug = "rbac-product-" + UUID.randomUUID().toString().substring(0, 8);
		String createBody = productBody("RBAC Product", slug, "10.00", 5);

		HttpResponse<String> createUnauth = postProduct(null, createBody);
		assertEquals(401, createUnauth.statusCode(), createUnauth.body());

		HttpResponse<String> createAsUser = postProduct(user, createBody);
		assertEquals(403, createAsUser.statusCode(), createAsUser.body());

		HttpResponse<String> createAsAdmin = postProduct(admin, createBody);
		assertEquals(201, createAsAdmin.statusCode(), createAsAdmin.body());
		String productId = JsonPath.read(createAsAdmin.body(), "$.id");
		String version = JsonPath.read(createAsAdmin.body(), "$.version").toString();
		String etag = "\"" + version + "\"";
		assertThat(createAsAdmin.headers().firstValue("Location")).isPresent();

		String updateBody = productUpdateBody("RBAC Product Updated", "12.00", 4);

		HttpResponse<String> updateUnauth = putProduct(null, productId, updateBody, etag);
		assertEquals(401, updateUnauth.statusCode(), updateUnauth.body());

		HttpResponse<String> updateAsUser = putProduct(user, productId, updateBody, etag);
		assertEquals(403, updateAsUser.statusCode(), updateAsUser.body());

		HttpResponse<String> missingIfMatch = putProduct(admin, productId, updateBody, null);
		assertEquals(428, missingIfMatch.statusCode(), missingIfMatch.body());

		HttpResponse<String> staleIfMatch = putProduct(admin, productId, updateBody, "\"999\"");
		assertEquals(412, staleIfMatch.statusCode(), staleIfMatch.body());

		HttpResponse<String> adminGetBefore = get("/api/products/" + productId);
		assertEquals(200, adminGetBefore.statusCode(), adminGetBefore.body());
		assertThat(JsonPath.<String>read(adminGetBefore.body(), "$.name")).isEqualTo("RBAC Product");
		assertThat(((Number) JsonPath.read(adminGetBefore.body(), "$.version")).longValue())
			.isEqualTo(Long.parseLong(version));

		HttpResponse<String> updateAsAdmin = putProduct(admin, productId, updateBody, etag);
		assertEquals(200, updateAsAdmin.statusCode(), updateAsAdmin.body());
		assertThat(JsonPath.<String>read(updateAsAdmin.body(), "$.name")).isEqualTo("RBAC Product Updated");
		assertThat(updateAsAdmin.headers().firstValue("ETag")).isPresent();
	}

	private String register(String prefix, UserRole role) {
		String email = prefix + "-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test User", role));
		return jwtService.issueAccessToken(user);
	}

	private static String productBody(String name, String slug, String price, int stock) {
		return """
				{"name":"%s","slug":"%s","description":"desc","price":%s,"stock":%d,"categorySlug":"audio"}
				""".formatted(name, slug, price, stock);
	}

	private static String productUpdateBody(String name, String price, int stock) {
		return """
				{"name":"%s","description":"updated","price":%s,"stock":%d,"categorySlug":"audio"}
				""".formatted(name, price, stock);
	}

	private HttpResponse<String> postProduct(@Nullable String token, String body) throws Exception {
		return send("POST", "/api/products", body, token, Map.of());
	}

	private HttpResponse<String> putProduct(@Nullable String token, String productId, String body,
			@Nullable String ifMatch) throws Exception {
		Map<String, String> headers = ifMatch == null ? Map.of() : Map.of("If-Match", ifMatch);
		return send("PUT", "/api/products/" + productId, body, token, headers);
	}

	private HttpResponse<String> get(String path) throws Exception {
		return send("GET", path, null, null, Map.of());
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
