package com.shopstack.cart.internal.web.changequantity;

import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.application.changequantity.ChangeCartItemQuantityCommand;
import com.shopstack.cart.internal.application.changequantity.ChangeCartItemQuantityCommandHandler;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.cart.internal.web.CartMutationResponses;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CART)
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart operations")
public class ChangeCartItemQuantityController {

	private final ChangeCartItemQuantityCommandHandler handler;

	@PatchMapping("/items/{productId}")
	@Operation(summary = "Change cart item quantity",
			description = "Changes quantity for a cart item. Requires If-Match ETag.",
			operationId = "changeCartItemQuantity")
	@SecurityRequirement(name = "bearer-jwt")
	@CartMutationResponses
	ResponseEntity<CartResponse> changeQuantity(@PathVariable UUID productId,
			@RequestHeader(value = "If-Match", required = false) String ifMatch,
			@Valid @RequestBody UpdateCartItemRequest request, @AuthenticationPrincipal Jwt jwt) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		CartResponse response = handler.handle(new ChangeCartItemQuantityCommand(CurrentUser.from(jwt).id(), productId,
				request.quantity(), expectedVersion));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
