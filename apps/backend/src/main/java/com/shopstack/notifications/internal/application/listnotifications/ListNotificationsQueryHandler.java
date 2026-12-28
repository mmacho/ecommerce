package com.shopstack.notifications.internal.application.listnotifications;

import com.shopstack.notifications.internal.application.NotificationResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ListNotificationsQueryHandler {

	private final ListNotifications useCase;

	public Page<NotificationResponse> handle(@Valid ListNotificationsQuery query) {
		return useCase.handle(query);
	}

}
