package com.shopstack.notifications.internal.application.unreadcount;

import com.shopstack.notifications.internal.domain.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UnreadNotificationsCounter {

	private final NotificationRepository repository;

	@Transactional(readOnly = true)
	public long handle(GetUnreadNotificationsCountQuery query) {
		return repository.countByUserIdAndReadFalse(query.userId());
	}

}
