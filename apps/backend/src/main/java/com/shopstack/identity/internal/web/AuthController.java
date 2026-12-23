package com.shopstack.identity.internal.web;

import com.shopstack.identity.internal.service.AuthService;
import com.shopstack.identity.internal.web.dto.AuthResponse;
import com.shopstack.identity.internal.web.dto.LoginRequest;
import com.shopstack.identity.internal.web.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

  private final AuthService auth;

  AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  AuthResponse register(@Valid @RequestBody RegisterRequest request) {
    return AuthResponse.from(
        auth.register(request.email(), request.password(), request.displayName()));
  }

  @PostMapping("/login")
  AuthResponse login(@Valid @RequestBody LoginRequest request) {
    return AuthResponse.from(auth.login(request.email(), request.password()));
  }

  /** Echoes the validated token claims; useful to debug the Angular auth interceptor. */
  @GetMapping("/me")
  AuthResponse.UserResponse me(@AuthenticationPrincipal Jwt jwt) {
    return new AuthResponse.UserResponse(
        java.util.UUID.fromString(jwt.getSubject()),
        jwt.getClaimAsString("email"),
        jwt.getClaimAsString("name"),
        jwt.getClaimAsString("role"));
  }
}
