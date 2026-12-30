package com.shopstack.notifications.internal.application.markread;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.notifications.internal.application.NotificationResponseMapper;
import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Notification read marker")
class NotificationReadMarkerTest {

	@Mock
	private NotificationRepository repository;

	@InjectMocks
	private NotificationReadMarker useCase;

	@Test
	@DisplayName("marks notification as read when version matches")
	void handle_marksRead() {
		UUID notificationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Notification notification = mock(Notification.class);
		NotificationResponse response = mock(NotificationResponse.class);
		when(notification.getVersion()).thenReturn(1L);
		when(repository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.of(notification));
		try (MockedStatic<NotificationResponseMapper> mapper = Mockito.mockStatic(NotificationResponseMapper.class)) {
			mapper.when(() -> NotificationResponseMapper.toResponse(notification)).thenReturn(response);

			NotificationResponse result = useCase.handle(new MarkNotificationReadCommand(notificationId, userId, 1L));

			assertThat(result).isSameAs(response);
			verify(notification).markRead();
		}
	}

	@Test
	@DisplayName("throws not found when notification does not exist")
	void handle_missing_throwsNotFound() {
		UUID notificationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		when(repository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.handle(new MarkNotificationReadCommand(notificationId, userId, 0L)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("throws precondition failed on version mismatch")
	void handle_versionMismatch_throws() {
		UUID notificationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Notification notification = mock(Notification.class);
		when(notification.getVersion()).thenReturn(2L);
		when(repository.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.of(notification));

		assertThatThrownBy(() -> useCase.handle(new MarkNotificationReadCommand(notificationId, userId, 1L)))
			.isInstanceOf(ApiException.PreconditionFailed.class);
		verify(notification, never()).markRead();
	}

	@Test
	@DisplayName("rejects other user's notification without mutation")
	void handle_otherUser_throwsNotFoundWithoutMutation() {
		UUID notificationId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID otherUserId = UUID.fromString("00000000-0000-0000-0000-000000000099");
		when(repository.findByIdAndUserId(notificationId, otherUserId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase.handle(new MarkNotificationReadCommand(notificationId, otherUserId, 0L)))
			.isInstanceOf(ApiException.NotFound.class);
	}

}
