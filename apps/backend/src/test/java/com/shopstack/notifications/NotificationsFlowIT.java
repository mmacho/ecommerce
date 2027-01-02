package com.shopstack.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jayway.jsonpath.JsonPath;
import com.shopstack.BaseIT;
import com.shopstack.identity.internal.domain.UserAccount;
import com.shopstack.identity.internal.domain.UserRepository;
import com.shopstack.identity.internal.domain.UserRole;
import com.shopstack.identity.internal.security.JwtService;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommand;
import com.shopstack.notifications.internal.application.notifyuser.NotifyUserCommandHandler;
import com.shopstack.notifications.internal.domain.NotificationType;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("Notifications Flow IT (behavior harness)")
class NotificationsFlowIT extends BaseIT {

	@Autowired
	UserRepository userRepository;

	@Autowired
	JwtService jwtService;

	@Autowired
	NotifyUserCommandHandler notifyUser;

	@Test
	void notificationsEndpoints_requireAuthentication() throws Exception {
		HttpResponse<String> response = get("/api/notifications", null);

		assertEquals(401, response.statusCode(), response.body());
	}

	@Test
	void notificationsEndpoints_scopeToOwnerAndEnforceMarkReadMatrix() throws Exception {
		Auth owner = register("notif-owner");
		Auth other = register("notif-other");

		notifyUser.handle(new NotifyUserCommand(owner.userId(), UUID.randomUUID(), NotificationType.PAYMENT_SUCCEEDED,
				"Pago recibido", "Pago ok", "owner@test.dev"));
		notifyUser.handle(new NotifyUserCommand(other.userId(), UUID.randomUUID(), NotificationType.PAYMENT_FAILED,
				"Pago fallido", "Pago ko", "other@test.dev"));

		HttpResponse<String> ownerList = get("/api/notifications", owner.token());
		assertEquals(200, ownerList.statusCode(), ownerList.body());
		assertThat(((Number) JsonPath.read(ownerList.body(), "$.totalElements")).longValue()).isEqualTo(1);
		assertThat(JsonPath.<String>read(ownerList.body(), "$.content[0].subject")).isEqualTo("Pago recibido");
		assertThat(JsonPath.<Boolean>read(ownerList.body(), "$.content[0].read")).isFalse();

		HttpResponse<String> otherList = get("/api/notifications", other.token());
		assertEquals(200, otherList.statusCode(), otherList.body());
		assertThat(((Number) JsonPath.read(otherList.body(), "$.totalElements")).longValue()).isEqualTo(1);
		assertThat(JsonPath.<String>read(otherList.body(), "$.content[0].subject")).isEqualTo("Pago fallido");

		HttpResponse<String> ownerUnread = get("/api/notifications/unread-count", owner.token());
		assertEquals(200, ownerUnread.statusCode(), ownerUnread.body());
		assertThat(((Number) JsonPath.read(ownerUnread.body(), "$.unread")).longValue()).isEqualTo(1);

		HttpResponse<String> otherUnread = get("/api/notifications/unread-count", other.token());
		assertEquals(200, otherUnread.statusCode(), otherUnread.body());
		assertThat(((Number) JsonPath.read(otherUnread.body(), "$.unread")).longValue()).isEqualTo(1);

		String notificationId = JsonPath.read(ownerList.body(), "$.content[0].id");
		String version = JsonPath.read(ownerList.body(), "$.content[0].version").toString();
		String etag = "\"" + version + "\"";

		HttpResponse<String> missingIfMatch = markRead(owner.token(), notificationId, null);
		assertEquals(428, missingIfMatch.statusCode(), missingIfMatch.body());

		HttpResponse<String> malformedIfMatch = markRead(owner.token(), notificationId, "bad-etag");
		assertEquals(400, malformedIfMatch.statusCode(), malformedIfMatch.body());

		HttpResponse<String> stale = markRead(owner.token(), notificationId, "\"999\"");
		assertEquals(412, stale.statusCode(), stale.body());

		HttpResponse<String> crossUser = markRead(other.token(), notificationId, etag);
		assertEquals(404, crossUser.statusCode(), crossUser.body());

		HttpResponse<String> ownerAfterRejected = get("/api/notifications", owner.token());
		assertEquals(200, ownerAfterRejected.statusCode(), ownerAfterRejected.body());
		assertThat(JsonPath.<Boolean>read(ownerAfterRejected.body(), "$.content[0].read")).isFalse();
		assertThat(((Number) JsonPath.read(ownerAfterRejected.body(), "$.content[0].version")).longValue())
			.isEqualTo(Long.parseLong(version));

		HttpResponse<String> markedRead = markRead(owner.token(), notificationId, etag);
		assertEquals(200, markedRead.statusCode(), markedRead.body());
		assertThat(JsonPath.<Boolean>read(markedRead.body(), "$.read")).isTrue();
		assertThat(markedRead.headers().firstValue("ETag")).isPresent();

		HttpResponse<String> ownerUnreadAfter = get("/api/notifications/unread-count", owner.token());
		assertEquals(200, ownerUnreadAfter.statusCode(), ownerUnreadAfter.body());
		assertThat(((Number) JsonPath.read(ownerUnreadAfter.body(), "$.unread")).longValue()).isZero();

		HttpResponse<String> otherUnreadAfter = get("/api/notifications/unread-count", other.token());
		assertEquals(200, otherUnreadAfter.statusCode(), otherUnreadAfter.body());
		assertThat(((Number) JsonPath.read(otherUnreadAfter.body(), "$.unread")).longValue()).isEqualTo(1);
	}

	private Auth register(String prefix) {
		String email = prefix + "-" + UUID.randomUUID() + "@example.com";
		UserAccount user = userRepository.save(new UserAccount(email, "N/A", "Test User", UserRole.USER));
		return new Auth(jwtService.issueAccessToken(user), user.getId());
	}

	private record Auth(String token, UUID userId) {
	}

	private HttpResponse<String> markRead(String token, String notificationId, @Nullable String ifMatch)
			throws Exception {
		Map<String, String> headers = ifMatch == null ? Map.of() : Map.of("If-Match", ifMatch);
		return send("PATCH", "/api/notifications/" + notificationId + "/read", null, token, headers);
	}

	private HttpResponse<String> get(String path, @Nullable String token) throws Exception {
		return send("GET", path, null, token, Map.of());
	}

	private HttpResponse<String> send(String method, String path, @Nullable String body, @Nullable String token,
			Map<String, String> extraHeaders) throws Exception {
		HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl() + path))
			.header("Content-Type", "application/json");
		if (token != null) {
			builder.header("Authorization", "Bearer " + token);
		}
		extraHeaders.forEach(builder::header);
		builder.method(method,
				body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
		return httpClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
	}

}
