package com.shopstack.notifications.internal.web.list;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQuery;
import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQueryHandler;
import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
public class ListNotificationsController {

	private final ListNotificationsQueryHandler handler;

	@GetMapping
	@Operation(summary = "List notifications", description = "Lists notifications for the authenticated user.",
			operationId = "listNotifications")
	@SecurityRequirement(name = "bearer-jwt")
	ResponseEntity<PageResponse<NotificationResponse>> list(@ParameterObject @PageableDefault(size = 20,
			sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable, @AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity
			.ok(PageResponse.from(handler.handle(new ListNotificationsQuery(CurrentUser.from(jwt).id(), pageable))));
	}

}
