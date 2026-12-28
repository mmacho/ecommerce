package com.shopstack.identity.internal.config;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Optional production-safe bootstrap for the first admin account.
 *
 * <p>
 * Disabled by default. Enable explicitly with env vars; never commit credentials.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.bootstrap-admin.enabled", havingValue = "true")
class AdminBootstrapRunner implements ApplicationRunner {

	private final UserRepository repository;

	private final PasswordEncoder passwordEncoder;

	private final AdminBootstrapProperties properties;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		String email = properties.email();
		String password = properties.password();
		if (email == null || email.isBlank() || password == null || password.isBlank()) {
			log.warn("Admin bootstrap enabled but email/password missing; skipping");
			return;
		}
		if (repository.existsByEmailIgnoreCase(email)) {
			return;
		}
		repository
			.save(new UserAccount(email, passwordEncoder.encode(password), properties.displayName(), UserRole.ADMIN));
		log.info("Bootstrapped admin account {}", email);
	}

}
