package com.shopstack.identity.internal.application.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExternalUserSyncServiceTest {

	@Mock
	private UserRepository repository;

	@InjectMocks
	private ExternalUserSyncService service;

	@Test
	void createsNewExternalUserWhenNotFound() {
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub")).thenReturn(Optional.empty());
		when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.empty());
		when(repository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		UserAccount user = service.sync("iss", "sub", "user@example.com", "User Name", List.of("USER"), true);

		assertThat(user.getEmail()).isEqualTo("user@example.com");
		assertThat(user.getDisplayName()).isEqualTo("User Name");
		assertThat(user.getRole()).isEqualTo(UserRole.USER);
		assertThat(user.getExternalIssuer()).isEqualTo("iss");
		assertThat(user.getExternalSubject()).isEqualTo("sub");
		verify(repository).save(any(UserAccount.class));
	}

	@Test
	void linksExistingLocalUserByEmail() {
		UserAccount existing = new UserAccount("user@example.com", "hash", "Old Name", UserRole.USER);
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub")).thenReturn(Optional.empty());
		when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(existing));

		UserAccount user = service.sync("iss", "sub", "user@example.com", "New Name", List.of("USER"), true);

		assertThat(user).isSameAs(existing);
		assertThat(user.getExternalIssuer()).isEqualTo("iss");
		assertThat(user.getExternalSubject()).isEqualTo("sub");
		assertThat(user.getDisplayName()).isEqualTo("New Name");
	}

	@Test
	void updatesExistingExternalUser() {
		UserAccount existing = UserAccount.external("iss", "sub", "old@example.com", "Old", UserRole.USER);
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub")).thenReturn(Optional.of(existing));

		UserAccount user = service.sync("iss", "sub", "admin@example.com", "Admin", List.of("ADMIN"), true);

		assertThat(user).isSameAs(existing);
		assertThat(user.getEmail()).isEqualTo("admin@example.com");
		assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
	}

	@Test
	void defaultsToUserRoleAndDerivesDisplayName() {
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub")).thenReturn(Optional.empty());
		when(repository.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.empty());
		when(repository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		UserAccount user = service.sync("iss", "sub", "user@example.com", " ", List.of(), true);

		assertThat(user.getRole()).isEqualTo(UserRole.USER);
		assertThat(user.getDisplayName()).isEqualTo("user");
	}

	@Test
	void generatesFallbackEmailWhenMissing() {
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub-1")).thenReturn(Optional.empty());
		when(repository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		UserAccount user = service.sync("iss", "sub-1", null, null, null, false);

		assertThat(user.getEmail()).isEqualTo("user-sub-1@external.local");
		assertThat(user.getDisplayName()).isEqualTo("user-sub-1");
		assertThat(user.getRole()).isEqualTo(UserRole.USER);
	}

	@Test
	void doesNotLinkByEmailWhenEmailNotVerified() {
		when(repository.findByExternalIssuerAndExternalSubject("iss", "sub")).thenReturn(Optional.empty());
		when(repository.save(any(UserAccount.class))).thenAnswer(inv -> inv.getArgument(0));

		UserAccount user = service.sync("iss", "sub", "user@example.com", "User", List.of("USER"), false);

		assertThat(user.getExternalIssuer()).isEqualTo("iss");
		verify(repository).save(any(UserAccount.class));
	}

}
