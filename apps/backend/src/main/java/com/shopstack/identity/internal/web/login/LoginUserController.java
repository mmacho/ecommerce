package com.shopstack.identity.internal.web.login;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.identity.internal.application.login.LoginUserQuery;
import com.shopstack.identity.internal.application.login.LoginUserQueryHandler;
import com.shopstack.identity.internal.web.dto.AuthResponse;
import com.shopstack.identity.internal.web.dto.LoginRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentication operations")
public class LoginUserController {

	private final LoginUserQueryHandler handler;

	@PostMapping(ApiPaths.AUTH_LOGIN)
	@Operation(summary = "Login user", description = "Authenticates a user and returns a JWT.",
			operationId = "loginUser")
	@ApiResponses({ @ApiResponse(responseCode = "200", description = "Authenticated"),
			@ApiResponse(responseCode = "400", description = "Invalid credentials or request") })
	ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
		return ResponseEntity
			.ok(AuthResponse.from(handler.handle(new LoginUserQuery(request.email(), request.password()))));
	}

}
