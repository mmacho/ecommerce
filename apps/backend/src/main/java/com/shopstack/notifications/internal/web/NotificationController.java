package com.shopstack.notifications.internal.web;

import com.shopstack.notifications.internal.service.NotificationService;
import com.shopstack.notifications.internal.web.dto.NotificationResponse;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.PageResponse;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
class NotificationController {

  private final NotificationService notifications;

  NotificationController(NotificationService notifications) {
    this.notifications = notifications;
  }

  @GetMapping
  PageResponse<NotificationResponse> list(
      @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable,
      @AuthenticationPrincipal Jwt jwt) {
    return PageResponse.from(
        notifications.list(CurrentUser.from(jwt).id(), pageable).map(NotificationResponse::from));
  }

  @GetMapping("/unread-count")
  Map<String, Long> unreadCount(@AuthenticationPrincipal Jwt jwt) {
    return Map.of("unread", notifications.unreadCount(CurrentUser.from(jwt).id()));
  }

  @PatchMapping("/{id}/read")
  NotificationResponse markRead(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    return NotificationResponse.from(notifications.markRead(id, CurrentUser.from(jwt).id()));
  }
}
