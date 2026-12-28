package com.shopstack.catalog.internal.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.BaseIT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
		properties = { "shopstack.mcp.enabled=true" })
@DisplayName("Mcp Server Security IT")
class McpServerSecurityIT extends BaseIT {

	@Test
	void mcpEndpoint_requiresAuthentication() throws Exception {
		HttpRequest request = HttpRequest.newBuilder()
			.uri(URI.create(baseUrl() + "/mcp"))
			.header("Accept", "application/json")
			.GET()
			.build();

		HttpResponse<String> response = httpClient().send(request, HttpResponse.BodyHandlers.ofString());

		assertThat(response.statusCode()).isEqualTo(401);
	}

}
