package com.shopstack.identity.internal.application.sync;

import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExternalUserSyncService {

	private final UserRepository repository;

	@Transactional
	public UserAccount sync(String issuer, String subject, @Nullable String email, @Nullable String displayName,
			@Nullable List<String> roles, boolean emailVerified) {
		UserRole role = resolveRole(email, roles);
		String normalizedEmail = normalizeEmail(email, subject);
		String safeName = (displayName == null || displayName.isBlank()) ? defaultName(normalizedEmail) : displayName;
		return repository.findByExternalIssuerAndExternalSubject(issuer, subject).map(existing -> {
			existing.syncProfile(normalizedEmail, safeName, role);
			return existing;
		}).orElseGet(() -> {
			// Link by email only when the IdP verified it (prevents account takeover).
			if (emailVerified && email != null && !email.isBlank()) {
				return repository.findByEmailIgnoreCase(normalizedEmail).map(existing -> {
					existing.linkExternalIdentity(issuer, subject);
					existing.syncProfile(normalizedEmail, safeName, role);
					return existing;
				})
					.orElseGet(() -> repository
						.save(UserAccount.external(issuer, subject, normalizedEmail, safeName, role)));
			}
			return repository.save(UserAccount.external(issuer, subject, normalizedEmail, safeName, role));
		});
	}

	private static UserRole resolveRole(@Nullable String email, @Nullable List<String> roles) {
		if (roles != null && roles.stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r))) {
			return UserRole.ADMIN;
		}
		return UserRole.USER;
	}

	private static String normalizeEmail(@Nullable String email, String subject) {
		if (email != null && !email.isBlank()) {
			return email.toLowerCase(Locale.ROOT);
		}
		return ("user-" + subject + "@external.local").toLowerCase(Locale.ROOT);
	}

	private static String defaultName(String email) {
		int at = email.indexOf('@');
		return at > 0 ? email.substring(0, at) : email;
	}

}
