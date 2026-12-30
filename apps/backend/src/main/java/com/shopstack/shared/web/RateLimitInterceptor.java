package com.shopstack.shared.web;

import com.shopstack.shared.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Minimal in-memory sliding-window rate limiter for sensitive endpoints.
 *
 * <p>
 * Trade-off: this is per-instance and resets on restart. Good enough for a single-node
 * learning deployment; a distributed system would use Redis or a gateway policy instead.
 */
@Slf4j
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

	private static final long WINDOW_MS = 60_000L;

	private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

	private final RateLimitProperties properties;

	public RateLimitInterceptor(RateLimitProperties properties) {
		this.properties = properties;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
		String bucket = bucket(request.getRequestURI(), request.getMethod());
		if (bucket != null) {
			String key = request.getRemoteAddr() + "|" + bucket;
			long now = System.currentTimeMillis();

			Deque<Long> window = hits.computeIfAbsent(key, ignored -> new ArrayDeque<>());
			synchronized (window) {
				while (!window.isEmpty() && now - window.peekFirst() >= WINDOW_MS) {
					window.pollFirst();
				}
				if (window.size() >= properties.requestsPerMinute()) {
					log.warn("security_event=rate_limited bucket={} method={} path={}", bucket, request.getMethod(),
							request.getRequestURI());
					throw new ApiException.TooManyRequests(
							"Rate limit exceeded for " + bucket + ". Retry in less than a minute.");
				}
				window.addLast(now);
			}
		}
		return true;
	}

	static @Nullable String bucket(String path, String method) {
		if (path.startsWith("/api/auth")) {
			return "auth";
		}
		if (path.startsWith("/api/payments")) {
			return "payments";
		}
		if (path.startsWith("/api/orders") && "POST".equalsIgnoreCase(method)) {
			return "orders";
		}
		return null;
	}

}
