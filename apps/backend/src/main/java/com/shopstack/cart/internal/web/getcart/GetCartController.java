package com.shopstack.cart.internal.web.getcart;

import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.application.getcart.GetCartQuery;
import com.shopstack.cart.internal.application.getcart.GetCartQueryHandler;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CART)
@RequiredArgsConstructor
@Tag(name = "Cart", description = "Shopping cart operations")
public class GetCartController {

	private final GetCartQueryHandler handler;

	@GetMapping
	@Operation(summary = "Get cart", description = "Returns the authenticated user's cart.", operationId = "getCart")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Cart found",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "401", description = "Unauthorized") })
	ResponseEntity<CartResponse> get(@AuthenticationPrincipal Jwt jwt) {
		CartResponse response = handler.handle(new GetCartQuery(CurrentUser.from(jwt).id()));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
