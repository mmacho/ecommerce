package com.shopstack.identity.internal.config;

import com.shopstack.shared.web.ApiPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import lombok.RequiredArgsConstructor;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
public class CookieCsrfFilter extends OncePerRequestFilter {

	private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

	private static final String CSRF_COOKIE = "XSRF-TOKEN";

	private static final String CSRF_HEADER = "X-XSRF-TOKEN";

	private final BffProperties bffProperties;

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		if (path == null || !path.startsWith("/api/")) {
			return true;
		}
		// Auth bootstrap endpoints are cross-site redirects; they don't use cookie
		// session auth.
		if (path.startsWith(ApiPaths.AUTH)) {
			return true;
		}
		String auth = request.getHeader("Authorization");
		if (auth != null && auth.toLowerCase(Locale.ROOT).startsWith("bearer ")) {
			return true;
		}
		return SAFE_METHODS.contains(request.getMethod());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String sessionId = readCookie(request, bffProperties.cookieName());
		if (sessionId == null || sessionId.isBlank()) {
			filterChain.doFilter(request, response);
			return;
		}
		String cookie = readCookie(request, CSRF_COOKIE);
		String header = request.getHeader(CSRF_HEADER);
		if (cookie == null || cookie.isBlank() || header == null || !cookie.equals(header)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid CSRF token");
			return;
		}
		filterChain.doFilter(request, response);
	}

	private static @Nullable String readCookie(HttpServletRequest request, String name) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}
		for (Cookie cookie : cookies) {
			if (name.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}
		return null;
	}

}
