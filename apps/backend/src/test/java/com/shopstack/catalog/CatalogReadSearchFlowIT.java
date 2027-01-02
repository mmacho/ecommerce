package com.shopstack.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.shopstack.BaseIT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Catalog Read/Search Flow IT (behavior harness)")
class CatalogReadSearchFlowIT extends BaseIT {

	@Test
	void readAndSearch_rejectInvalidRequestsWithStableErrors() throws Exception {
		HttpResponse<String> unknownProduct = get("/api/products/" + UUID.randomUUID());
		assertEquals(404, unknownProduct.statusCode(), unknownProduct.body());

		HttpResponse<String> malformedId = get("/api/products/not-a-uuid");
		assertEquals(400, malformedId.statusCode(), malformedId.body());

		HttpResponse<String> invalidMinPrice = get("/api/products?minPrice=abc");
		assertEquals(400, invalidMinPrice.statusCode(), invalidMinPrice.body());

		HttpResponse<String> unknownField = get("/api/products?fields=notAField");
		assertEquals(400, unknownField.statusCode(), unknownField.body());

		HttpResponse<String> emptyFieldSelection = get("/api/products?fields=,");
		assertEquals(400, emptyFieldSelection.statusCode(), emptyFieldSelection.body());
	}

	private HttpResponse<String> get(String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl() + path)).GET().build();
		return httpClient().send(request, HttpResponse.BodyHandlers.ofString());
	}

}
