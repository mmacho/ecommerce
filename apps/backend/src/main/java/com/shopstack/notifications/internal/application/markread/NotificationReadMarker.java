package com.shopstack.notifications.internal.application.markread;

import com.shopstack.notifications.internal.application.NotificationResponseMapper;
import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.shared.error.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationReadMarker {

	private final NotificationRepository repository;

	@Transactional
	public NotificationResponse handle(MarkNotificationReadCommand command) {
		Notification notification = repository.findByIdAndUserId(command.notificationId(), command.userId())
			.orElseThrow(
					() -> new ApiException.NotFound("Notification %s not found".formatted(command.notificationId())));
		if (!command.expectedVersion().equals(notification.getVersion())) {
			throw new ApiException.PreconditionFailed(
					"Notification %s version mismatch. Refresh the resource and retry."
						.formatted(command.notificationId()));
		}
		notification.markRead();
		return NotificationResponseMapper.toResponse(notification);
	}

}
