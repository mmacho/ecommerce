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
 * Creates demo accounts for local learning only ({@code app.seed-demo-data=true}).
 *
 * <p>
 * Never enable it in production: the credentials are public knowledge.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
@RequiredArgsConstructor
class DemoDataSeeder implements ApplicationRunner {

	private final UserRepository repository;

	private final PasswordEncoder passwordEncoder;

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		seed("admin@shopstack.dev", "Admin123!", "Ada Admin", UserRole.ADMIN);
		seed("customer@shopstack.dev", "Customer123!", "Cora Customer", UserRole.USER);
	}

	private void seed(String email, String password, String name, UserRole role) {
		if (repository.existsByEmailIgnoreCase(email)) {
			return;
		}
		repository.save(new UserAccount(email, passwordEncoder.encode(password), name, role));
		log.info("Seeded demo {} account {}", role, email);
	}

}
