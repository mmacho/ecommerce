package com.shopstack.cart.internal.web.additem;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.cart.internal.application.additem.AddCartItemCommand;
import com.shopstack.cart.internal.application.additem.AddCartItemCommandHandler;
import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.shared.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CART)
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart operations")
public class AddCartItemController {

	private final AddCartItemCommandHandler handler;

	@PostMapping("/items")
	@Operation(summary = "Add cart item", description = "Adds an item to the cart.", operationId = "addCartItem")
	@SecurityRequirement(name = "bearer-jwt")
	ResponseEntity<CartResponse> add(@Valid @RequestBody AddCartItemRequest request, @AuthenticationPrincipal Jwt jwt) {

		return ResponseEntity.ok(handler
			.handle(new AddCartItemCommand(CurrentUser.from(jwt).id(), request.productId(), request.quantity())));
	}

}
