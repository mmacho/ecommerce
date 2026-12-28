package com.shopstack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Exports the live OpenAPI contract to {@code target/openapi.json}.
 *
 * <p>
 * CI uses this artifact for the TypeScript client drift check, so the contract is always
 * generated from the running application instead of being maintained by hand.
 */
@DisplayName("Open Api Snapshot IT")
class OpenApiSnapshotIT extends BaseIT {

	@Test
	void writesOpenApiJson() throws Exception {
		String url = baseUrl() + "/v3/api-docs";
		HttpResponse<String> response = httpClient().send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
				HttpResponse.BodyHandlers.ofString());

		assertEquals(200, response.statusCode(), response.body());
		String contract = response.body();
		assertThat(contract).contains("\"openapi\"").contains("/api/products").contains("/api/orders");

		Path target = Path.of("target", "openapi.json");
		Files.createDirectories(target.getParent());
		Files.writeString(target, contract);
	}

}
