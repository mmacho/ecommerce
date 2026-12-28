package com.shopstack.orders.internal.web.place;

import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommand;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.web.dto.PlaceOrderRequest;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.ORDERS)
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order operations")
public class PlaceOrderController {

	private final PlaceOrderCommandHandler handler;

	@PostMapping
	@Operation(summary = "Place order", description = "Places a new order.", operationId = "placeOrder")
	@SecurityRequirement(name = "bearer-jwt")
	ResponseEntity<OrderResponse> place(@RequestHeader("Idempotency-Key") String idempotencyKey,
			@Valid @RequestBody PlaceOrderRequest request, @AuthenticationPrincipal Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		OrderResponse created = handler.handle(new PlaceOrderCommand(user.id(), user.email(), idempotencyKey,
				request.items()
					.stream()
					.map(item -> new PlaceOrderCommand.Line(item.productId(), item.quantity()))
					.toList()));
		return ResponseEntity.created(URI.create(ApiPaths.ORDERS + "/" + created.id())).body(created);
	}

}
