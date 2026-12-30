package com.shopstack.identity.internal.domain;

import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "web_sessions", schema = "identity")
public class WebSession extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotNull
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@NotNull
	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@NotNull
	@Column(name = "last_seen_at", nullable = false)
	private Instant lastSeenAt;

	@Size(max = 64)
	@Column(name = "ip_address", length = 64)
	private String ipAddress;

	@Size(max = 512)
	@Column(name = "user_agent", length = 512)
	private String userAgent;

	public WebSession(UUID userId, Instant createdAt, Instant expiresAt, @Nullable String ipAddress,
			@Nullable String userAgent) {
		this.id = Uuids.v7();
		this.userId = userId;
		this.expiresAt = expiresAt;
		this.lastSeenAt = createdAt;
		this.ipAddress = ipAddress;
		this.userAgent = userAgent;
	}

	public boolean isActive(Instant now) {
		return revokedAt == null && expiresAt.isAfter(now);
	}

	public void touch(Instant now) {
		this.lastSeenAt = now;
	}

	public void revoke(Instant now) {
		if (this.revokedAt == null) {
			this.revokedAt = now;
		}
	}

}
