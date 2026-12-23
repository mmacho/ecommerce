package com.shopstack.shared.web;

import com.shopstack.shared.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Minimal in-memory sliding-window rate limiter for sensitive endpoints.
 *
 * <p>Trade-off: this is per-instance and resets on restart. Good enough for a single-node learning
 * deployment; a distributed system would use Redis or a gateway policy instead.
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

  private static final long WINDOW_MS = 60_000L;

  private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
  private final int maxRequestsPerMinute;

  public RateLimitInterceptor(
      @Value("${app.rate-limit.requests-per-minute:60}") int maxRequestsPerMinute) {
    this.maxRequestsPerMinute = maxRequestsPerMinute;
  }

  @Override
  public boolean preHandle(
      HttpServletRequest request, HttpServletResponse response, Object handler) {
    String path = request.getRequestURI();
    if (!isSensitive(path)) {
      return true;
    }

    String bucket = path.startsWith("/api/auth") ? "auth" : "payments";
    String key = request.getRemoteAddr() + "|" + bucket;
    long now = System.currentTimeMillis();

    Deque<Long> window = hits.computeIfAbsent(key, ignored -> new ArrayDeque<>());
    synchronized (window) {
      while (!window.isEmpty() && now - window.peekFirst() >= WINDOW_MS) {
        window.pollFirst();
      }
      if (window.size() >= maxRequestsPerMinute) {
        throw new ApiException.TooManyRequests(
            "Rate limit exceeded for " + bucket + ". Retry in less than a minute.");
      }
      window.addLast(now);
    }
    return true;
  }

  private boolean isSensitive(String path) {
    return path.startsWith("/api/auth") || path.startsWith("/api/payments");
  }
}
