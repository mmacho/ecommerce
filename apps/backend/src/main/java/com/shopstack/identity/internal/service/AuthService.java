package com.shopstack.identity.internal.service;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthService {

  private final UserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
  }

  @Transactional
  public AuthResult register(String email, String rawPassword, String displayName) {
    if (users.existsByEmailIgnoreCase(email)) {
      throw new ApiException.Conflict("An account with that email already exists.");
    }
    UserAccount user =
        users.save(
            new UserAccount(
                email, passwordEncoder.encode(rawPassword), displayName, UserRole.USER));
    return resultFor(user);
  }

  public AuthResult login(String email, String rawPassword) {
    UserAccount user =
        users
            .findByEmailIgnoreCase(email)
            .filter(candidate -> passwordEncoder.matches(rawPassword, candidate.getPasswordHash()))
            .orElseThrow(() -> new ApiException.BadRequest("Invalid email or password."));
    return resultFor(user);
  }

  private AuthResult resultFor(UserAccount user) {
    return new AuthResult(
        jwtService.issueAccessToken(user),
        jwtService.ttlSeconds(),
        user.getId(),
        user.getEmail(),
        user.getDisplayName(),
        user.getRole().name());
  }

  public record AuthResult(
      String accessToken,
      long expiresInSeconds,
      UUID userId,
      String email,
      String displayName,
      String role) {}
}
