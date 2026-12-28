package com.shopstack.notifications.internal.web.unreadcount;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQuery;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQueryHandler;
import com.shopstack.shared.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.NOTIFICATIONS)
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User notification operations")
public class GetUnreadNotificationsCountController {

	private final GetUnreadNotificationsCountQueryHandler handler;

	@GetMapping(ApiPaths.NOTIFICATIONS_UNREAD_COUNT)
	@Operation(summary = "Get unread notifications count", description = "Returns unread notification count.",
			operationId = "getUnreadNotificationsCount")
	@SecurityRequirement(name = "bearer-jwt")
	ResponseEntity<Map<String, Long>> unreadCount(@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity
			.ok(Map.of("unread", handler.handle(new GetUnreadNotificationsCountQuery(CurrentUser.from(jwt).id()))));
	}

}
