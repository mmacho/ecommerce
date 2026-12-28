package com.shopstack.notifications.internal.application.markread;

import com.shopstack.notifications.internal.application.NotificationResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class MarkNotificationReadCommandHandler {

	private final NotificationReadMarker useCase;

	public NotificationResponse handle(@Valid MarkNotificationReadCommand command) {
		return useCase.handle(command);
	}

}
