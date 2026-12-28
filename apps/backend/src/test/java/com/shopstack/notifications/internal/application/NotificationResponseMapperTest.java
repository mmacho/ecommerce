package com.shopstack.notifications.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationType;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Notification response mapper")
class NotificationResponseMapperTest {

	@Test
	@DisplayName("maps notification with null version to zero")
	void toResponse_nullVersion_maps() {
		Notification notification = mock(Notification.class);
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
		when(notification.getId()).thenReturn(id);
		when(notification.getOrderId()).thenReturn(orderId);
		when(notification.getType()).thenReturn(NotificationType.ORDER_CREATED);
		when(notification.getSubject()).thenReturn("Subject");
		when(notification.getBody()).thenReturn("Body");
		when(notification.isRead()).thenReturn(false);
		when(notification.getCreatedAt()).thenReturn(createdAt);
		when(notification.getVersion()).thenReturn(null);

		NotificationResponse response = NotificationResponseMapper.toResponse(notification);

		assertThat(response.id()).isEqualTo(id);
		assertThat(response.orderId()).isEqualTo(orderId);
		assertThat(response.type()).isEqualTo("ORDER_CREATED");
		assertThat(response.subject()).isEqualTo("Subject");
		assertThat(response.body()).isEqualTo("Body");
		assertThat(response.read()).isFalse();
		assertThat(response.createdAt()).isEqualTo(createdAt);
		assertThat(response.version()).isZero();
	}

	@Test
	@DisplayName("maps notification version when present")
	void toResponse_withVersion_maps() {
		Notification notification = mock(Notification.class);
		when(notification.getId()).thenReturn(UUID.randomUUID());
		when(notification.getOrderId()).thenReturn(null);
		when(notification.getType()).thenReturn(NotificationType.ORDER_CREATED);
		when(notification.getSubject()).thenReturn("s");
		when(notification.getBody()).thenReturn("b");
		when(notification.isRead()).thenReturn(true);
		when(notification.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(notification.getVersion()).thenReturn(5L);

		NotificationResponse response = NotificationResponseMapper.toResponse(notification);

		assertThat(response.version()).isEqualTo(5L);
		assertThat(response.read()).isTrue();
	}

}
