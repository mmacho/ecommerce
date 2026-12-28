package com.shopstack.cart.internal.web.removeitem;

import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.application.removeitem.RemoveCartItemCommand;
import com.shopstack.cart.internal.application.removeitem.RemoveCartItemCommandHandler;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.cart.internal.web.CartMutationResponses;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CART)
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart operations")
public class RemoveCartItemController {

	private final RemoveCartItemCommandHandler handler;

	@DeleteMapping("/items/{productId}")
	@Operation(summary = "Remove cart item", description = "Removes an item from the cart. Requires If-Match ETag.",
			operationId = "removeCartItem")
	@SecurityRequirement(name = "bearer-jwt")
	@CartMutationResponses
	ResponseEntity<CartResponse> remove(@PathVariable UUID productId,
			@RequestHeader(value = "If-Match", required = false) String ifMatch, @AuthenticationPrincipal Jwt jwt) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		CartResponse response = handler
			.handle(new RemoveCartItemCommand(CurrentUser.from(jwt).id(), productId, expectedVersion));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
