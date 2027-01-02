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

@DisplayName("Catalog Mutation Contract Flow IT (behavior harness)")
class CatalogMutationContractFlowIT extends BaseIT {

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Test
	void catalogMutations_enforceValidationAndBusinessContracts() throws Exception {
		String admin = registerAdmin();

		HttpResponse<String> invalidCreate = postProduct(admin, """
				{"name":"","slug":"","description":"d","price":0,"stock":-1,"categorySlug":""}
				""");
		assertEquals(400, invalidCreate.statusCode(), invalidCreate.body());

		HttpResponse<String> unknownCategory = postProduct(admin,
				productBody("Good Name", uniqueSlug(), "10.00", 1, "missing-category"));
		assertEquals(404, unknownCategory.statusCode(), unknownCategory.body());

		String slug = uniqueSlug();
		HttpResponse<String> created = postProduct(admin, productBody("Catalog Contract", slug, "10.00", 5, "audio"));
		assertEquals(201, created.statusCode(), created.body());
		String productId = JsonPath.read(created.body(), "$.id");
		String version = JsonPath.read(created.body(), "$.version").toString();
		String etag = "\"" + version + "\"";

		HttpResponse<String> duplicateSlug = postProduct(admin, productBody("Another Name", slug, "12.00", 3, "audio"));
		assertEquals(409, duplicateSlug.statusCode(), duplicateSlug.body());

		HttpResponse<String> invalidUpdate = putProduct(admin, productId, """
				{"name":"","description":"d","price":0,"stock":-1,"categorySlug":""}
				""", etag);
		assertEquals(400, invalidUpdate.statusCode(), invalidUpdate.body());

		HttpResponse<String> unknownProduct = putProduct(admin, UUID.randomUUID().toString(),
				productUpdateBody("Name", "10.00", 1, "audio"), "\"0\"");
		assertEquals(404, unknownProduct.statusCode(), unknownProduct.body());

		HttpResponse<String> unknownCategoryOnUpdate = putProduct(admin, productId,
				productUpdateBody("Name", "10.00", 1, "missing-category"), etag);
		assertEquals(404, unknownCategoryOnUpdate.statusCode(), unknownCategoryOnUpdate.body());

		HttpResponse<String> afterRejectedUpdate = get("/api/products/" + productId);
		assertEquals(200, afterRejectedUpdate.statusCode(), afterRejectedUpdate.body());
		assertThat(JsonPath.<String>read(afterRejectedUpdate.body(), "$.name")).isEqualTo("Catalog Contract");
		assertThat(JsonPath.<String>read(afterRejectedUpdate.body(), "$.categorySlug")).isEqualTo("audio");
		assertThat(((Number) JsonPath.read(afterRejectedUpdate.body(), "$.version")).longValue())
			.isEqualTo(Long.parseLong(version));
	}

	private String registerAdmin() {
		String email = "catalog-admin-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Admin User", UserRole.ADMIN));
		return jwtService.issueAccessToken(user);
	}

	private static String uniqueSlug() {
		return "catalog-contract-" + UUID.randomUUID().toString().substring(0, 8);
	}

	private static String productBody(String name, String slug, String price, int stock, String categorySlug) {
		return """
				{"name":"%s","slug":"%s","description":"desc","price":%s,"stock":%d,"categorySlug":"%s"}
				""".formatted(name, slug, price, stock, categorySlug);
	}

	private static String productUpdateBody(String name, String price, int stock, String categorySlug) {
		return """
				{"name":"%s","description":"updated","price":%s,"stock":%d,"categorySlug":"%s"}
				""".formatted(name, price, stock, categorySlug);
	}

	private HttpResponse<String> postProduct(String token, String body) throws Exception {
		return send("POST", "/api/products", body, token, Map.of());
	}

	private HttpResponse<String> putProduct(String token, String productId, String body, @Nullable String ifMatch)
			throws Exception {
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
