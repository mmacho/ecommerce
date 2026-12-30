package com.shopstack.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@DisplayName("PageSizeLimitInterceptor")
class PageSizeLimitInterceptorTest {

	private final PageSizeLimitInterceptor interceptor = new PageSizeLimitInterceptor(new WebProperties(100));

	@Test
	@DisplayName("allows missing or valid size")
	void allowsValidSize() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setParameter("size", "20");
		assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), new Object())).isTrue();
	}

	@Test
	@DisplayName("rejects oversized size")
	void rejectsOversized() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setParameter("size", "101");
		assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
			.isInstanceOf(ApiException.BadRequest.class)
			.hasMessageContaining("Page size must be <=");
	}

	@Test
	@DisplayName("rejects invalid size")
	void rejectsInvalid() {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.setParameter("size", "abc");
		assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), new Object()))
			.isInstanceOf(ApiException.BadRequest.class);
	}

}
