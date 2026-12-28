package com.shopstack.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.shopstack.BaseIT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Full-context controller/integration smoke test (real HTTP + real PostgreSQL).
 */
@DisplayName("Products Api IT")
class ProductsApiIT extends BaseIT {

	@Test
	void getProducts_returnsOk() throws Exception {
		HttpResponse<String> response = httpClient().send(
				HttpRequest.newBuilder(URI.create(baseUrl() + "/api/products?page=0&size=5")).GET().build(),
				HttpResponse.BodyHandlers.ofString());

		assertEquals(200, response.statusCode(), response.body());
		assertThat(response.body()).contains("\"content\"").contains("\"totalElements\"");
	}

}
