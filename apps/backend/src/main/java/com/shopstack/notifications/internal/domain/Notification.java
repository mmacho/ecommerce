package com.shopstack.notifications.internal.domain;

import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "notifications", schema = "notifications")
public class Notification extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotNull
	@Column(name = "user_id", nullable = false)
	private UUID userId;

	@Column(name = "order_id")
	private UUID orderId;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private NotificationType type;

	@NotBlank
	@Size(max = 200)
	@Column(nullable = false, length = 200)
	private String subject;

	@NotBlank
	@Size(max = 1000)
	@Column(nullable = false, length = 1000)
	private String body;

	@Column(nullable = false)
	private boolean read;

	public Notification(UUID userId, @Nullable UUID orderId, NotificationType type, String subject, String body) {
		this.id = Uuids.v7();
		this.userId = userId;
		this.orderId = orderId;
		this.type = type;
		this.subject = subject;
		this.body = body;
		this.read = false;
	}

	public void markRead() {
		this.read = true;
	}

}
