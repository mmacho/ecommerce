package com.shopstack.notifications.internal.application.notifyuser;

import com.shopstack.notifications.internal.domain.Notification;
import com.shopstack.notifications.internal.domain.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import com.shopstack.notifications.internal.config.NotificationsProperties;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class NotifyUser {

	private final NotificationRepository repository;

	private final JavaMailSender mailSender;

	private final boolean emailEnabled;

	private final String fromAddress;

	public NotifyUser(NotificationRepository repository, JavaMailSender mailSender,
			NotificationsProperties properties) {
		this.repository = repository;
		this.mailSender = mailSender;
		this.emailEnabled = properties.emailEnabled();
		this.fromAddress = properties.from();
	}

	@Transactional
	public void handle(NotifyUserCommand command) {
		if (command.orderId() != null && repository.existsByOrderIdAndType(command.orderId(), command.type())) {
			log.debug("Skipping duplicated {} notification for order {}", command.type(), command.orderId());
			return;
		}
		repository.save(new Notification(command.userId(), command.orderId(), command.type(), command.subject(),
				command.body()));
		String email = command.email();
		if (!emailEnabled || email == null || email.isBlank()) {
			return;
		}
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setFrom(fromAddress);
			message.setTo(email);
			message.setSubject("[ShopStack] " + command.subject());
			message.setText(command.body());
			mailSender.send(message);
		}
		catch (MailException ex) {
			log.warn("Could not send notification email to {}: {}", email, ex.getMessage());
		}
	}

}
