package com.shopstack.identity.internal.application.login;

import com.shopstack.identity.internal.application.AuthResult;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoginUser {

	private final UserRepository repository;

	private final PasswordEncoder passwordEncoder;

	private final JwtService jwtService;

	@Transactional(readOnly = true)
	public AuthResult handle(LoginUserQuery query) {
		UserAccount user = repository.findByEmailIgnoreCase(query.email())
			.filter(candidate -> passwordEncoder.matches(query.password(), candidate.getPasswordHash()))
			.orElseThrow(() -> new ApiException.BadRequest("Invalid email or password."));
		String token = jwtService.issueAccessToken(user);
		return new AuthResult(token, jwtService.ttlSeconds(), user.getId(), user.getEmail(), user.getDisplayName(),
				user.getRole().name());
	}

}
