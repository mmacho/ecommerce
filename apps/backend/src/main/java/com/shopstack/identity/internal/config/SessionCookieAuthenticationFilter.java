package com.shopstack.identity.internal.config;

import com.shopstack.identity.internal.application.bff.authenticate.AuthenticateBffSessionQuery;
import com.shopstack.identity.internal.application.bff.authenticate.AuthenticateBffSessionQueryHandler;
import com.shopstack.shared.web.ApiPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class SessionCookieAuthenticationFilter extends OncePerRequestFilter {

	private final BffProperties bffProperties;

	private final AuthenticateBffSessionQueryHandler authenticateBffSessionQueryHandler;

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		if (path == null || !path.startsWith("/api/")) {
			return true;
		}
		// BFF flow endpoints manage cookies themselves; /api/auth/me needs session auth.
		if (path.equals(ApiPaths.AUTH + "/login") || path.equals(ApiPaths.AUTH + "/callback")
				|| path.equals(ApiPaths.AUTH + "/logout")) {
			return true;
		}
		String auth = request.getHeader("Authorization");
		return auth != null && auth.toLowerCase(Locale.ROOT).startsWith("bearer ");
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		if (SecurityContextHolder.getContext().getAuthentication() == null) {
			String sessionId = readCookie(request, bffProperties.cookieName());
			if (sessionId != null) {
				authenticateBffSessionQueryHandler.handle(new AuthenticateBffSessionQuery(sessionId))
					.ifPresent(auth -> SecurityContextHolder.getContext().setAuthentication(auth));
			}
		}
		filterChain.doFilter(request, response);
	}

	private static @Nullable String readCookie(HttpServletRequest request, String name) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null || name == null || name.isBlank()) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (name.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
				return cookie.getValue();
			}
		}
		return null;
	}

}
