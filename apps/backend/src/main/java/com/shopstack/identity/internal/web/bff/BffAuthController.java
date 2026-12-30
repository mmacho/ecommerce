package com.shopstack.identity.internal.web.bff;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import com.shopstack.identity.internal.application.bff.completecallback.CompleteBffCallbackCommand;
import com.shopstack.identity.internal.application.bff.completecallback.CompleteBffCallbackCommandHandler;
import com.shopstack.identity.internal.application.bff.logout.LogoutBffSessionCommand;
import com.shopstack.identity.internal.application.bff.logout.LogoutBffSessionCommandHandler;
import com.shopstack.identity.internal.application.bff.startlogin.StartBffLoginQuery;
import com.shopstack.identity.internal.application.bff.startlogin.StartBffLoginQueryHandler;
import com.shopstack.identity.internal.config.BffProperties;
import com.shopstack.shared.web.ApiPaths;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
public class BffAuthController {

	private static final String STATE_COOKIE = "shopstack_oidc_state";

	private static final String NONCE_COOKIE = "shopstack_oidc_nonce";

	private static final String VERIFIER_COOKIE = "shopstack_oidc_verifier";

	private static final String RETURN_TO_COOKIE = "shopstack_oidc_return_to";

	private static final String CSRF_COOKIE = "XSRF-TOKEN";

	private final StartBffLoginQueryHandler startBffLoginQueryHandler;

	private final CompleteBffCallbackCommandHandler completeBffCallbackCommandHandler;

	private final LogoutBffSessionCommandHandler logoutBffSessionCommandHandler;

	private final BffProperties bffProperties;

	@GetMapping("/login")
	public void login(@RequestParam(name = "returnTo", required = false) String returnTo, HttpServletResponse response)
			throws IOException {
		OidcBffClient.AuthStart start = startBffLoginQueryHandler.handle(new StartBffLoginQuery(returnTo));
		addTempCookie(response, STATE_COOKIE, start.state());
		addTempCookie(response, NONCE_COOKIE, start.nonce());
		addTempCookie(response, VERIFIER_COOKIE, start.codeVerifier());
		addTempCookie(response, RETURN_TO_COOKIE, start.returnTo());
		response.sendRedirect(start.authorizationUrl());
	}

	@GetMapping("/callback")
	public void callback(@RequestParam(name = "code", required = false) String code,
			@RequestParam(name = "state", required = false) String state, HttpServletRequest request,
			HttpServletResponse response) throws IOException {
		String expectedState = readCookie(request, STATE_COOKIE);
		String nonce = readCookie(request, NONCE_COOKIE);
		String verifier = readCookie(request, VERIFIER_COOKIE);
		String returnTo = sanitizeReturnTo(readCookie(request, RETURN_TO_COOKIE));
		clearTempCookie(response, STATE_COOKIE);
		clearTempCookie(response, NONCE_COOKIE);
		clearTempCookie(response, VERIFIER_COOKIE);
		clearTempCookie(response, RETURN_TO_COOKIE);
		if (expectedState == null || !expectedState.equals(state)) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid OIDC state");
			return;
		}
		UUID sessionId = completeBffCallbackCommandHandler
			.handle(new CompleteBffCallbackCommand(code == null ? "" : code, nonce != null ? nonce : "",
					verifier != null ? verifier : "", clientIp(request), request.getHeader("User-Agent")));
		ResponseCookie sessionCookie = ResponseCookie.from(bffProperties.cookieName(), sessionId.toString())
			.httpOnly(true)
			.secure(bffProperties.cookieSecure())
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ofSeconds(Math.max(60, bffProperties.sessionTtlSeconds())))
			.build();
		ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE, OidcBffClient.randomToken(16))
			.httpOnly(false) // NOSONAR java:S3330 - double-submit CSRF token must be
								// readable by SPA JS
			.secure(bffProperties.cookieSecure())
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ofSeconds(Math.max(60, bffProperties.sessionTtlSeconds())))
			.build();
		response.addHeader(HttpHeaders.SET_COOKIE, sessionCookie.toString());
		response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
		response.sendRedirect(returnTo);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
		String sessionId = readCookie(request, bffProperties.cookieName());
		logoutBffSessionCommandHandler.handle(new LogoutBffSessionCommand(sessionId));
		clearCookie(response, bffProperties.cookieName(), true);
		clearCookie(response, CSRF_COOKIE, false);
		return ResponseEntity.noContent().build();
	}

	private void addTempCookie(HttpServletResponse response, String name, String value) {
		ResponseCookie cookie = ResponseCookie.from(name, value)
			.httpOnly(true)
			.secure(bffProperties.cookieSecure())
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ofMinutes(5))
			.build();
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}

	private void clearTempCookie(HttpServletResponse response, String name) {
		clearCookie(response, name, true);
	}

	private void clearCookie(HttpServletResponse response, String name, boolean httpOnly) {
		ResponseCookie cookie = ResponseCookie.from(name, "")
			.httpOnly(httpOnly)
			.secure(bffProperties.cookieSecure())
			.sameSite("Lax")
			.path("/")
			.maxAge(Duration.ZERO)
			.build();
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}

	private static @Nullable String readCookie(HttpServletRequest request, @Nullable String name) {
		if (request.getCookies() == null) {
			return null;
		}
		for (var cookie : request.getCookies()) {
			if (name != null && name.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}
		return null;
	}

	private static String sanitizeReturnTo(@Nullable String returnTo) {
		return OidcBffClient.sanitizeReturnTo(returnTo);
	}

	private static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
		}
		return request.getRemoteAddr();
	}

}
