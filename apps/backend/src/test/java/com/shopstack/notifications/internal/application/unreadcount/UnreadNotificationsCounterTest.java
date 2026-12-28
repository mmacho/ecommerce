package com.shopstack.notifications.internal.application.unreadcount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.domain.NotificationRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Unread notifications counter")
class UnreadNotificationsCounterTest {

	@Mock
	private NotificationRepository repository;

	@InjectMocks
	private UnreadNotificationsCounter useCase;

	@Test
	@DisplayName("returns unread count from repository")
	void handle_returnsCount() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.countByUserIdAndReadFalse(userId)).thenReturn(3L);

		assertThat(useCase.handle(new GetUnreadNotificationsCountQuery(userId))).isEqualTo(3L);
	}

}
