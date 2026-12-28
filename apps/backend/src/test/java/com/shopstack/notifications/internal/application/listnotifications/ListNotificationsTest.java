package com.shopstack.notifications.internal.application.listnotifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.notifications.internal.application.NotificationResponseMapper;
import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
@DisplayName("List notifications")
class ListNotificationsTest {

	@Mock
	private NotificationRepository repository;

	@InjectMocks
	private ListNotifications useCase;

	@Test
	@DisplayName("maps repository page to response page")
	void handle_mapsPage() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		PageRequest pageable = PageRequest.of(0, 10);
		Notification notification = mock(Notification.class);
		NotificationResponse response = mock(NotificationResponse.class);
		when(repository.findByUserId(userId, pageable)).thenReturn(new PageImpl<>(List.of(notification), pageable, 1));
		try (MockedStatic<NotificationResponseMapper> mapper = Mockito.mockStatic(NotificationResponseMapper.class)) {
			mapper.when(() -> NotificationResponseMapper.toResponse(notification)).thenReturn(response);

			Page<NotificationResponse> result = useCase.handle(new ListNotificationsQuery(userId, pageable));

			assertThat(result.getContent()).containsExactly(response);
		}
	}

}
