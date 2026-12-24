package com.shopstack.notifications.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.notifications.internal.domain.NotificationType;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class NotificationServiceTest {

  private final NotificationRepository notifications = mock(NotificationRepository.class);
  private final JavaMailSender mailSender = mock(JavaMailSender.class);

  @Test
  void notifyUser_savesAndSendsEmail() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    when(notifications.existsByOrderIdAndType(any(), any())).thenReturn(false);
    when(notifications.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

    service.notifyUser(
        UUID.randomUUID(),
        UUID.randomUUID(),
        NotificationType.ORDER_CREATED,
        "Subject",
        "Body",
        "user@test.dev");

    verify(notifications).save(any(Notification.class));
    verify(mailSender).send(any(SimpleMailMessage.class));
  }

  @Test
  void notifyUser_skipsDuplicateForSameOrderAndType() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    UUID orderId = UUID.randomUUID();
    when(notifications.existsByOrderIdAndType(orderId, NotificationType.ORDER_CREATED))
        .thenReturn(true);

    service.notifyUser(
        UUID.randomUUID(),
        orderId,
        NotificationType.ORDER_CREATED,
        "Subject",
        "Body",
        "user@test.dev");

    verify(notifications, never()).save(any());
    verify(mailSender, never()).send(any(SimpleMailMessage.class));
  }

  @Test
  void notifyUser_swallowMailFailures() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    when(notifications.existsByOrderIdAndType(any(), any())).thenReturn(false);
    when(notifications.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));
    org.mockito.Mockito.doThrow(new MailException("boom") {})
        .when(mailSender)
        .send(any(SimpleMailMessage.class));

    service.notifyUser(
        UUID.randomUUID(),
        UUID.randomUUID(),
        NotificationType.ORDER_CREATED,
        "Subject",
        "Body",
        "user@test.dev");

    verify(notifications).save(any(Notification.class));
  }

  @Test
  void notifyUser_doesNotSendWhenDisabledOrMissingEmail() {
    NotificationService service =
        new NotificationService(notifications, mailSender, false, "from@test");
    when(notifications.existsByOrderIdAndType(any(), any())).thenReturn(false);
    when(notifications.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

    service.notifyUser(
        UUID.randomUUID(), null, NotificationType.ORDER_CREATED, "Subject", "Body", " ");

    verify(mailSender, never()).send(any(SimpleMailMessage.class));
  }

  @Test
  void listAndUnreadCount_delegateToRepository() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    UUID userId = UUID.randomUUID();
    when(notifications.findByUserId(userId, Pageable.unpaged())).thenReturn(Page.empty());
    when(notifications.countByUserIdAndReadFalse(userId)).thenReturn(3L);

    assertThat(service.list(userId, Pageable.unpaged())).isEmpty();
    assertThat(service.unreadCount(userId)).isEqualTo(3L);
  }

  @Test
  void markRead_marksAndReturns() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    UUID userId = UUID.randomUUID();
    UUID notificationId = UUID.randomUUID();
    Notification notification =
        new Notification(userId, null, NotificationType.ORDER_CREATED, "S", "B");
    when(notifications.findByIdAndUserId(notificationId, userId))
        .thenReturn(Optional.of(notification));

    Notification result = service.markRead(notificationId, userId);

    assertThat(result.isRead()).isTrue();
  }

  @Test
  void markRead_missingThrowsNotFound() {
    NotificationService service =
        new NotificationService(notifications, mailSender, true, "from@test");
    UUID userId = UUID.randomUUID();
    UUID notificationId = UUID.randomUUID();
    when(notifications.findByIdAndUserId(notificationId, userId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.markRead(notificationId, userId))
        .isInstanceOf(ApiException.NotFound.class);
  }
}
