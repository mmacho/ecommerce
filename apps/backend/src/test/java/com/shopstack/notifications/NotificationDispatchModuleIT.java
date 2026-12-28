package com.shopstack.notifications;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQuery;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQueryHandler;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommand;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommandHandler;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQuery;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQueryHandler;
import com.shopstack.notifications.internal.domain.NotificationType;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@TestPropertySource(properties = { "app.repository.email-enabled=false", "management.health.mail.enabled=false" })
@DisplayName("Notification Dispatch Module IT")
class NotificationDispatchModuleIT {

	@Autowired
	NotifyUserCommandHandler notifyUser;

	@Autowired
	ListNotificationsQueryHandler listNotifications;

	@Autowired
	GetUnreadNotificationsCountQueryHandler unreadCount;

	@MockitoBean
	JavaMailSender mailSender;

	@Test
	void notifiesAndListsUnreadForUser() {
		UUID userId = UUID.randomUUID();
		UUID orderId = UUID.randomUUID();

		notifyUser.handle(new NotifyUserCommand(userId, orderId, NotificationType.ORDER_CREATED, "Pedido recibido",
				"Hemos recibido tu pedido", "user@test.dev"));

		Page<NotificationResponse> page = listNotifications
			.handle(new ListNotificationsQuery(userId, PageRequest.of(0, 10)));

		assertThat(page.getContent()).hasSize(1);
		assertThat(page.getContent().getFirst().read()).isFalse();
		assertThat(unreadCount.handle(new GetUnreadNotificationsCountQuery(userId))).isEqualTo(1);
	}

	@Test
	void unreadCountIsZeroForUnknownUser() {
		assertThat(unreadCount.handle(new GetUnreadNotificationsCountQuery(UUID.randomUUID()))).isZero();
	}

}
