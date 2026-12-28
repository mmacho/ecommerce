package com.shopstack.notifications.internal.web.markread;

import com.shopstack.notifications.internal.application.NotificationResponse;
import com.shopstack.notifications.internal.application.markread.MarkNotificationReadCommand;
import com.shopstack.notifications.internal.application.markread.MarkNotificationReadCommandHandler;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.ApiPaths;
import com.shopstack.shared.web.Etags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.NOTIFICATIONS)
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "User notification operations")
public class MarkNotificationReadController {

	private final MarkNotificationReadCommandHandler handler;

	@PatchMapping("/{id}/read")
	@Operation(summary = "Mark notification as read",
			description = "Marks a notification as read. Requires If-Match ETag.", operationId = "markNotificationRead")
	@SecurityRequirement(name = "bearer-jwt")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "Notification updated",
					headers = @Header(name = "ETag", description = "Current resource version")),
			@ApiResponse(responseCode = "400", description = "Invalid request"),
			@ApiResponse(responseCode = "401", description = "Unauthorized"),
			@ApiResponse(responseCode = "404", description = "Notification not found"),
			@ApiResponse(responseCode = "412", description = "Precondition failed (stale version)"),
			@ApiResponse(responseCode = "428", description = "Precondition required (missing If-Match)") })
	ResponseEntity<NotificationResponse> markRead(@PathVariable UUID id,
			@RequestHeader(value = "If-Match", required = false) String ifMatch, @AuthenticationPrincipal Jwt jwt) {
		long expectedVersion = Etags.parseIfMatch(ifMatch);
		NotificationResponse response = handler
			.handle(new MarkNotificationReadCommand(id, CurrentUser.from(jwt).id(), expectedVersion));
		return ResponseEntity.ok().eTag(Etags.fromVersion(response.version())).body(response);
	}

}
