package com.shopstack.identity.internal.web.register;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.identity.internal.application.register.RegisterUserCommand;
import com.shopstack.identity.internal.application.register.RegisterUserCommandHandler;
import com.shopstack.identity.internal.web.dto.AuthResponse;
import com.shopstack.identity.internal.web.dto.RegisterRequest;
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
public class RegisterUserController {

	private final RegisterUserCommandHandler handler;

	@PostMapping(ApiPaths.AUTH_REGISTER)
	@Operation(summary = "Register user", description = "Registers a new user account.", operationId = "registerUser")
	@ApiResponses({ @ApiResponse(responseCode = "201", description = "User registered"),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "409", description = "Email already exists") })
	ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		AuthResponse response = AuthResponse
			.from(handler.handle(new RegisterUserCommand(request.email(), request.password(), request.displayName())));
		return ResponseEntity.status(201).body(response);
	}

}
