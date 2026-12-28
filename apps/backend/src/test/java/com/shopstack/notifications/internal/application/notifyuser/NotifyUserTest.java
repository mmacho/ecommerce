package com.shopstack.notifications.internal.application.notifyuser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.config.NotificationsProperties;
import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.notifications.internal.domain.NotificationType;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
@DisplayName("Notify user")
class NotifyUserTest {

	@Mock
	private NotificationRepository repository;

	@Mock
	private JavaMailSender mailSender;

	@Test
	@DisplayName("skips duplicated order notification")
	void handle_duplicateOrderNotification_skips() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.existsByOrderIdAndType(orderId, NotificationType.ORDER_CREATED)).thenReturn(true);
		NotifyUser useCase = new NotifyUser(repository, mailSender,
				new NotificationsProperties(true, "shop@shopstack.dev"));

		useCase.handle(new NotifyUserCommand(UUID.randomUUID(), orderId, NotificationType.ORDER_CREATED, "s", "b",
				"user@shopstack.dev"));

		verify(repository, never()).save(any());
		verify(mailSender, never()).send(any(SimpleMailMessage.class));
	}

	@Test
	@DisplayName("saves notification and sends email when enabled")
	void handle_savesAndSendsEmail() {
		NotifyUser useCase = new NotifyUser(repository, mailSender,
				new NotificationsProperties(true, "shop@shopstack.dev"));

		useCase.handle(new NotifyUserCommand(UUID.fromString("00000000-0000-0000-0000-000000000002"), null,
				NotificationType.ORDER_CREATED, "Subject", "Body", "user@shopstack.dev"));

		verify(repository).save(any(Notification.class));
		ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(captor.capture());
		assertThat(captor.getValue().getFrom()).isEqualTo("shop@shopstack.dev");
		assertThat(captor.getValue().getTo()).containsExactly("user@shopstack.dev");
		assertThat(captor.getValue().getSubject()).isEqualTo("[ShopStack] Subject");
		assertThat(captor.getValue().getText()).isEqualTo("Body");
	}

	@Test
	@DisplayName("saves notification but skips email when disabled")
	void handle_emailDisabled_skipsSend() {
		NotifyUser useCase = new NotifyUser(repository, mailSender,
				new NotificationsProperties(false, "shop@shopstack.dev"));

		useCase.handle(new NotifyUserCommand(UUID.randomUUID(), null, NotificationType.ORDER_CREATED, "s", "b",
				"user@shopstack.dev"));

		verify(repository).save(any(Notification.class));
		verify(mailSender, never()).send(any(SimpleMailMessage.class));
	}

	@Test
	@DisplayName("swallows mail exception after saving notification")
	void handle_mailFailure_doesNotThrow() {
		NotifyUser useCase = new NotifyUser(repository, mailSender,
				new NotificationsProperties(true, "shop@shopstack.dev"));
		doThrow(new MailSendException("smtp down")).when(mailSender).send(any(SimpleMailMessage.class));

		useCase.handle(new NotifyUserCommand(UUID.randomUUID(), null, NotificationType.ORDER_CREATED, "s", "b",
				"user@shopstack.dev"));

		verify(repository).save(any(Notification.class));
	}

}
