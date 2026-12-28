package com.shopstack.notifications.internal.application.unreadcount;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class GetUnreadNotificationsCountQueryHandler {

	private final UnreadNotificationsCounter useCase;

	public long handle(@Valid GetUnreadNotificationsCountQuery query) {
		return useCase.handle(query);
	}

}
