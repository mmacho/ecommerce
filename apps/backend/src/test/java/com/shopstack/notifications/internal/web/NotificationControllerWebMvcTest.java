package com.shopstack.notifications.internal.web;

import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.notifications.internal.application.listnotifications.ListNotificationsQueryHandler;
import com.shopstack.notifications.internal.application.markread.MarkNotificationReadCommandHandler;
import com.shopstack.notifications.internal.application.unreadcount.GetUnreadNotificationsCountQueryHandler;
import com.shopstack.notifications.internal.web.list.ListNotificationsController;
import com.shopstack.notifications.internal.web.markread.MarkNotificationReadController;
import com.shopstack.notifications.internal.web.unreadcount.GetUnreadNotificationsCountController;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.Objects;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest({ ListNotificationsController.class, GetUnreadNotificationsCountController.class,
		MarkNotificationReadController.class })
@AutoConfigureMockMvc(addFilters = false)
@Import({ GlobalExceptionHandler.class, NotificationControllerWebMvcTest.SecurityArgResolverConfig.class })
@DisplayName("Notification Controller Web Mvc")
class NotificationControllerWebMvcTest {

	private static final UUID NOTIFICATION_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ListNotificationsQueryHandler listHandler;

	@MockitoBean
	private GetUnreadNotificationsCountQueryHandler unreadHandler;

	@MockitoBean
	private MarkNotificationReadCommandHandler markReadHandler;

	@Test
	void markRead_invalidIdFormat_returns400ProblemDetail() throws Exception {
		mockMvc.perform(patch("/api/notifications/{id}/read", "not-a-uuid").with(userJwt()))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("type-mismatch"));
	}

	@Test
	void markRead_missingIfMatch_returns428() throws Exception {
		mockMvc.perform(patch("/api/notifications/{id}/read", NOTIFICATION_ID).with(userJwt()))
			.andExpect(status().isPreconditionRequired())
			.andExpect(jsonPath("$.code").value("precondition-required"));
	}

	@Test
	void markRead_malformedIfMatch_returns400() throws Exception {
		mockMvc
			.perform(patch("/api/notifications/{id}/read", NOTIFICATION_ID).with(userJwt()).header("If-Match", "bad"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("bad-request"));
	}

	@TestConfiguration
	static class SecurityArgResolverConfig implements WebMvcConfigurer {

		@Override
		public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
			resolvers.add(new AuthenticationPrincipalArgumentResolver());
		}

	}

	private static RequestPostProcessor userJwt() {
		return request -> {
			Jwt jwt = Jwt.withTokenValue("test-token")
				.header("alg", "none")
				.subject("00000000-0000-0000-0000-000000000001")
				.build();
			SecurityContextHolder.getContext()
				.setAuthentication(new JwtAuthenticationToken(jwt, List.of(), jwt.getSubject()));
			return request;
		};
	}

}
