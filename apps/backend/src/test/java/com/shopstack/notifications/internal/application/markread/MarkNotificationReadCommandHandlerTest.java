package com.shopstack.notifications.internal.application.markread;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.application.NotificationResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Mark Notification Read Command Handler")
class MarkNotificationReadCommandHandlerTest {

	@Mock
	private NotificationReadMarker useCase;

	@InjectMocks
	private MarkNotificationReadCommandHandler handler;

	@Test
	void handle_delegates() {
		UUID id = UUID.fromString("00000000-0000-0000-0000-000000000077");
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		MarkNotificationReadCommand cmd = new MarkNotificationReadCommand(id, userId, 0L);
		NotificationResponse response = new NotificationResponse(id, null, "ORDER_CREATED", "s", "b", true,
				Instant.parse("2026-01-01T00:00:00Z"), 0L);
		when(useCase.handle(cmd)).thenReturn(response);
		assertThat(handler.handle(cmd).read()).isTrue();
	}

}
