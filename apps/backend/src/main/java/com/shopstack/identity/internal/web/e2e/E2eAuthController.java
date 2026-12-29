package com.shopstack.identity.internal.web.e2e;

import com.shopstack.identity.internal.application.e2e.E2eTokenIssuer;
import com.shopstack.identity.internal.application.e2e.E2eTokenIssuer.E2eTokenResult;
import com.shopstack.identity.internal.web.dto.UserResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/e2e/auth")
@ConditionalOnProperty(name = "shopstack.e2e.auth.enabled", havingValue = "true")
class E2eAuthController {

	private final E2eTokenIssuer e2eTokenIssuer;

	E2eAuthController(E2eTokenIssuer e2eTokenIssuer) {
		this.e2eTokenIssuer = e2eTokenIssuer;
	}

	@PostMapping("/token")
	ResponseEntity<E2eTokenResponse> issueToken(@Valid @RequestBody E2eTokenRequest request) {
		E2eTokenResult result = e2eTokenIssuer.issue(request.email(), request.displayName(), request.role());
		return ResponseEntity.ok(new E2eTokenResponse(result.token(), new UserResponse(UUID.fromString(result.userId()),
				result.email(), result.displayName(), result.role())));
	}

	record E2eTokenRequest(@NotBlank @Email String email, @Size(max = 120) String displayName, String role) {
	}

	record E2eTokenResponse(String token, UserResponse user) {
	}

}
