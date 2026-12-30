package com.shopstack.identity.internal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users", schema = "identity")
public class UserAccount extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotBlank
	@Email
	@Size(max = 200)
	@Column(nullable = false, unique = true, length = 200)
	private String email;

	@Size(max = 100)
	@Column(name = "password_hash", length = 100)
	private String passwordHash;

	@NotBlank
	@Size(max = 120)
	@Column(name = "display_name", nullable = false, length = 120)
	private String displayName;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private UserRole role;

	@Size(max = 300)
	@Column(name = "external_issuer", length = 300)
	private String externalIssuer;

	@Size(max = 300)
	@Column(name = "external_subject", length = 300)
	private String externalSubject;

	public UserAccount(String email, String passwordHash, String displayName, UserRole role) {
		this.id = Uuids.v7();
		this.email = email.toLowerCase(Locale.ROOT);
		this.passwordHash = passwordHash;
		this.displayName = displayName;
		this.role = role;
	}

	public static UserAccount external(String issuer, String subject, String email, String displayName, UserRole role) {
		UserAccount user = new UserAccount(email, null, displayName, role);
		user.externalIssuer = issuer;
		user.externalSubject = subject;
		return user;
	}

	public void linkExternalIdentity(String issuer, String subject) {
		this.externalIssuer = issuer;
		this.externalSubject = subject;
	}

	public void syncProfile(String email, String displayName, UserRole role) {
		if (email != null && !email.isBlank()) {
			this.email = email.toLowerCase(Locale.ROOT);
		}
		if (displayName != null && !displayName.isBlank()) {
			this.displayName = displayName;
		}
		if (role != null) {
			this.role = role;
		}
	}

}
