package com.shopstack.identity.internal.application.e2e;

import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "shopstack.e2e.auth.enabled", havingValue = "true")
public class E2eTokenIssuer {

	private final UserRepository userRepository;

	private final JwtService jwtService;

	public E2eTokenIssuer(UserRepository userRepository, JwtService jwtService) {
		this.userRepository = userRepository;
		this.jwtService = jwtService;
	}

	public E2eTokenResult issue(String email, String displayName, String roleName) {
		String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
		UserRole role = "ADMIN".equalsIgnoreCase(roleName) ? UserRole.ADMIN : UserRole.USER;
		UserAccount user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElseGet(() -> {
			String resolvedName = (displayName == null || displayName.isBlank()) ? "E2E User" : displayName.trim();
			return userRepository.save(new UserAccount(normalizedEmail, "{e2e}-no-password", resolvedName, role));
		});
		String token = jwtService.issueAccessToken(user);
		return new E2eTokenResult(token, user.getId().toString(), user.getEmail(), user.getDisplayName(),
				user.getRole().name());
	}

	public record E2eTokenResult(String token, String userId, String email, String displayName, String role) {
	}

}
