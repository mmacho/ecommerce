package com.shopstack.notifications.internal.application.unreadcount;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Get Unread Notifications Count Query Handler")
class GetUnreadNotificationsCountQueryHandlerTest {

	@Mock
	private UnreadNotificationsCounter useCase;

	@InjectMocks
	private GetUnreadNotificationsCountQueryHandler handler;

	@Test
	void handle_delegates() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		GetUnreadNotificationsCountQuery query = new GetUnreadNotificationsCountQuery(userId);
		when(useCase.handle(query)).thenReturn(3L);
		assertThat(handler.handle(query)).isEqualTo(3L);
	}

}
