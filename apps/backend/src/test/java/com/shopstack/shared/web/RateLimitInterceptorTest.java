package com.shopstack.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("RateLimitInterceptor")
class RateLimitInterceptorTest {

	@Test
	@DisplayName("allows non-sensitive endpoints")
	void allowsNonSensitive() {
		RateLimitInterceptor interceptor = new RateLimitInterceptor(new RateLimitProperties(1));
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/products");
		assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
	}

	@Test
	@DisplayName("returns 429 when sensitive endpoint exceeds limit")
	void rejectsWhenExceeded() {
		RateLimitInterceptor interceptor = new RateLimitInterceptor(new RateLimitProperties(1));
		MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/payments/webhook");
		request.setRemoteAddr("127.0.0.1");
		assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();

		assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
			.isInstanceOf(ApiException.TooManyRequests.class);
	}

	@Test
	@DisplayName("limits order creation as sensitive business endpoint")
	void limitsOrderCreation() {
		assertThat(RateLimitInterceptor.bucket("/api/orders", "POST")).isEqualTo("orders");
		assertThat(RateLimitInterceptor.bucket("/api/orders/123", "GET")).isNull();
	}

}
