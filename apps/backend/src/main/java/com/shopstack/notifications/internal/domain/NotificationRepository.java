package com.shopstack.notifications.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface NotificationRepository
		extends JpaSpecificationExecutor<Notification>, JpaRepository<Notification, UUID> {

	Page<Notification> findByUserId(UUID userId, Pageable pageable);

	Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

	boolean existsByOrderIdAndType(UUID orderId, NotificationType type);

	long countByUserIdAndReadFalse(UUID userId);

}
