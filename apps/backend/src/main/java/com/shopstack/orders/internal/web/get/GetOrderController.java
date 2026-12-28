package com.shopstack.orders.internal.web.get;

import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.getorder.GetOrderQuery;
import com.shopstack.orders.internal.application.getorder.GetOrderQueryHandler;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.ORDERS)
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order operations")
public class GetOrderController {

	private final GetOrderQueryHandler handler;

	@GetMapping("/{id}")
	@Operation(summary = "Get order", description = "Returns an order by id.", operationId = "getOrder")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Order found",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "404", description = "Order not found") })
	ResponseEntity<OrderResponse> get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		OrderResponse response = handler.handle(new GetOrderQuery(id, user.id(), user.isAdmin()));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
