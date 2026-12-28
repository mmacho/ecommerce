package com.shopstack.orders.internal.web.cancel;

import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.cancelorder.CancelOrderCommand;
import com.shopstack.orders.internal.application.cancelorder.CancelOrderCommandHandler;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.ORDERS)
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order operations")
public class CancelOrderController {

	private final CancelOrderCommandHandler handler;

	@PostMapping("/{id}/cancel")
	@Operation(summary = "Cancel order", description = "Cancels an order. Requires If-Match ETag.",
			operationId = "cancelOrder")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Order cancelled",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "403", description = "Forbidden"),
			@ApiResponse(responseCode = "404", description = "Order not found"),
			@ApiResponse(responseCode = "409", description = "Business conflict"),
			@ApiResponse(responseCode = "412", description = "Precondition failed (stale version)"),
			@ApiResponse(responseCode = "428", description = "Precondition required (missing If-Match)") })
	ResponseEntity<OrderResponse> cancel(@PathVariable UUID id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch, @AuthenticationPrincipal Jwt jwt) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		CurrentUser user = CurrentUser.from(jwt);
		OrderResponse response = handler.handle(new CancelOrderCommand(id, expectedVersion, user.id(), user.isAdmin()));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
