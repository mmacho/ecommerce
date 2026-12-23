package com.shopstack.notifications.internal.service;

import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import com.shopstack.notifications.internal.domain.NotificationType;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {

  private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

  private final NotificationRepository notifications;
  private final JavaMailSender mailSender;
  private final boolean emailEnabled;
  private final String fromAddress;

  public NotificationService(
      NotificationRepository notifications,
      JavaMailSender mailSender,
      @Value("${app.notifications.email-enabled:true}") boolean emailEnabled,
      @Value("${app.notifications.from:no-reply@shopstack.dev}") String fromAddress) {
    this.notifications = notifications;
    this.mailSender = mailSender;
    this.emailEnabled = emailEnabled;
    this.fromAddress = fromAddress;
  }

  /**
   * Persists the in-app notification and, when enabled, sends the email.
   *
   * <p>Mail failures are logged but do not fail the domain event: the in-app inbox is the source of
   * truth and a real system would retry delivery through an outbox.
   */
  @Transactional
  public void notifyUser(
      UUID userId, UUID orderId, NotificationType type, String subject, String body, String email) {
    if (orderId != null && notifications.existsByOrderIdAndType(orderId, type)) {
      log.debug("Skipping duplicated {} notification for order {}", type, orderId);
      return;
    }
    notifications.save(new Notification(userId, orderId, type, subject, body));
    if (emailEnabled && email != null && !email.isBlank()) {
      try {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(email);
        message.setSubject("[ShopStack] " + subject);
        message.setText(body);
        mailSender.send(message);
      } catch (MailException ex) {
        log.warn("Could not send notification email to {}: {}", email, ex.getMessage());
      }
    }
  }

  public Page<Notification> list(UUID userId, Pageable pageable) {
    return notifications.findByUserId(userId, pageable);
  }

  public long unreadCount(UUID userId) {
    return notifications.countByUserIdAndReadFalse(userId);
  }

  @Transactional
  public Notification markRead(UUID notificationId, UUID userId) {
    Notification notification =
        notifications
            .findByIdAndUserId(notificationId, userId)
            .orElseThrow(() ->
                new ApiException.NotFound("Notification %s not found".formatted(notificationId)));
    notification.markRead();
    return notification;
  }
}
