package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@DisplayName("Admin bootstrap runner")
class AdminBootstrapRunnerTest {

	@Mock
	private UserRepository repository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Test
	@DisplayName("skips when credentials are missing")
	void run_missingCredentials_skips() {
		AdminBootstrapRunner runner = new AdminBootstrapRunner(repository, passwordEncoder,
				new AdminBootstrapProperties(true, " ", "password", "Admin"));

		runner.run(new DefaultApplicationArguments());

		verify(repository, never()).existsByEmailIgnoreCase(any());
		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("skips when admin already exists")
	void run_existingUser_skips() {
		AdminBootstrapRunner runner = new AdminBootstrapRunner(repository, passwordEncoder,
				new AdminBootstrapProperties(true, "admin@shopstack.dev", "password", "Admin"));
		when(repository.existsByEmailIgnoreCase("admin@shopstack.dev")).thenReturn(true);

		runner.run(new DefaultApplicationArguments());

		verify(repository, never()).save(any());
	}

	@Test
	@DisplayName("creates admin account when missing")
	void run_missingUser_createsAdmin() {
		AdminBootstrapRunner runner = new AdminBootstrapRunner(repository, passwordEncoder,
				new AdminBootstrapProperties(true, "admin@shopstack.dev", "password", "Admin"));
		when(repository.existsByEmailIgnoreCase("admin@shopstack.dev")).thenReturn(false);
		when(passwordEncoder.encode("password")).thenReturn("encoded");

		runner.run(new DefaultApplicationArguments());

		ArgumentCaptor<UserAccount> captor = ArgumentCaptor.forClass(UserAccount.class);
		verify(repository).save(captor.capture());
		UserAccount saved = captor.getValue();
		assertThat(saved.getEmail()).isEqualTo("admin@shopstack.dev");
		assertThat(saved.getPasswordHash()).isEqualTo("encoded");
		assertThat(saved.getDisplayName()).isEqualTo("Admin");
		assertThat(saved.getRole()).isEqualTo(UserRole.ADMIN);
	}

}
