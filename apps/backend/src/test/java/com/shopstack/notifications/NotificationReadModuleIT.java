package com.shopstack.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQuery;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQueryHandler;
import com.shopstack.notifications.internal.application.markread.MarkNotificationReadCommand;
import com.shopstack.notifications.internal.application.markread.MarkNotificationReadCommandHandler;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommand;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommandHandler;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQuery;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQueryHandler;
import com.shopstack.notifications.internal.domain.NotificationType;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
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
@DisplayName("Notification Read Module IT")
class NotificationReadModuleIT {

	@Autowired
	NotifyUserCommandHandler notifyUser;

	@Autowired
	MarkNotificationReadCommandHandler markRead;

	@Autowired
	ListNotificationsQueryHandler listNotifications;

	@Autowired
	GetUnreadNotificationsCountQueryHandler unreadCount;

	@MockitoBean
	JavaMailSender mailSender;

	@Test
	void marksNotificationAsRead() {
		UUID userId = UUID.randomUUID();
		notifyUser.handle(new NotifyUserCommand(userId, UUID.randomUUID(), NotificationType.PAYMENT_SUCCEEDED,
				"Pago recibido", "Pago ok", "user@test.dev"));

		NotificationResponse notification = listNotifications
			.handle(new ListNotificationsQuery(userId, PageRequest.of(0, 10)))
			.getContent()
			.getFirst();

		NotificationResponse read = markRead
			.handle(new MarkNotificationReadCommand(notification.id(), userId, notification.version()));

		assertThat(read.read()).isTrue();
		assertThat(unreadCount.handle(new GetUnreadNotificationsCountQuery(userId))).isZero();
	}

	@Test
	void rejectsMarkReadForUnknownNotification() {
		assertThatThrownBy(
				() -> markRead.handle(new MarkNotificationReadCommand(UUID.randomUUID(), UUID.randomUUID(), 0L)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	void markReadByOtherUserFailsWithoutMutation() {
		UUID owner = UUID.randomUUID();
		UUID other = UUID.randomUUID();
		notifyUser.handle(new NotifyUserCommand(owner, UUID.randomUUID(), NotificationType.PAYMENT_SUCCEEDED,
				"Pago recibido", "Pago ok", "owner@test.dev"));

		NotificationResponse notification = listNotifications
			.handle(new ListNotificationsQuery(owner, PageRequest.of(0, 10)))
			.getContent()
			.getFirst();

		assertThatThrownBy(() -> markRead
			.handle(new MarkNotificationReadCommand(notification.id(), other, notification.version())))
			.isInstanceOf(ApiException.NotFound.class);

		NotificationResponse after = listNotifications.handle(new ListNotificationsQuery(owner, PageRequest.of(0, 10)))
			.getContent()
			.getFirst();
		assertThat(after.read()).isFalse();
	}

}
