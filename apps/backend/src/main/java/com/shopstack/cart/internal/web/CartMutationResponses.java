package com.shopstack.cart.internal.web;

import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Cart updated",
				headers = @Header(name = "ETag", description = "Current resource version")),
		@ApiResponse(responseCode = "400", description = "Invalid request"),
		@ApiResponse(responseCode = "401", description = "Unauthorized"),
		@ApiResponse(responseCode = "404", description = "Cart item not found"),
		@ApiResponse(responseCode = "412", description = "Precondition failed (stale version)"),
		@ApiResponse(responseCode = "428", description = "Precondition required (missing If-Match)") })
public @interface CartMutationResponses {

}
