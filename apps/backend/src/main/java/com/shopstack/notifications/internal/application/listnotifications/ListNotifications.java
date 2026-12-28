package com.shopstack.notifications.internal.application.listnotifications;

import com.shopstack.notifications.internal.application.NotificationResponseMapper;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.notifications.internal.application.NotificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListNotifications {

	private final NotificationRepository repository;

	@Transactional(readOnly = true)
	public Page<NotificationResponse> handle(ListNotificationsQuery query) {
		return repository.findByUserId(query.userId(), query.pageable()).map(NotificationResponseMapper::toResponse);
	}

}
