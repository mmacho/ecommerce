package com.shopstack.identity.internal.application.register;

import com.shopstack.identity.internal.application.AuthResult;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegisterUser {

	private final UserRepository repository;

	private final PasswordEncoder passwordEncoder;

	private final JwtService jwtService;

	@Transactional
	public AuthResult handle(RegisterUserCommand command) {
		if (repository.existsByEmailIgnoreCase(command.email())) {
			throw new ApiException.Conflict("An account with that email already exists.");
		}
		UserAccount user = repository.save(new UserAccount(command.email(), passwordEncoder.encode(command.password()),
				command.displayName(), UserRole.USER));
		String token = jwtService.issueAccessToken(user);
		return new AuthResult(token, jwtService.ttlSeconds(), user.getId(), user.getEmail(), user.getDisplayName(),
				user.getRole().name());
	}

}
