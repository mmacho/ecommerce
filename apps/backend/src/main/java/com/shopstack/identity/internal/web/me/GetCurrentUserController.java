package com.shopstack.identity.internal.web.me;

import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.identity.internal.web.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.AUTH)
@Tag(name = "Auth", description = "Authentication operations")
public class GetCurrentUserController {

	@GetMapping(ApiPaths.AUTH_ME)
	@Operation(summary = "Get current user", description = "Returns the authenticated user profile.",
			operationId = "getCurrentUser")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Current user"),
			@ApiResponse(responseCode = "401", description = "Unauthorized") })
	ResponseEntity<UserResponse> me(@AuthenticationPrincipal Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		String name = jwt.getClaimAsString("name");
		return ResponseEntity.ok(new UserResponse(user.id(), user.email(), name == null ? "" : name, user.role()));
	}

}
