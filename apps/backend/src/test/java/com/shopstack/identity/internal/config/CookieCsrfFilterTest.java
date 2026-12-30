package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("CookieCsrfFilter")
class CookieCsrfFilterTest {

	private final BffProperties props = new BffProperties(false, "", "", "", "", "", "shopstack_session", 28800, false);

	private final CookieCsrfFilter filter = new CookieCsrfFilter(props);

	@Test
	@DisplayName("allows safe methods")
	void allowsSafeMethods() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/orders");
		req.setCookies(new Cookie("shopstack_session", "s1"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
	}

	@Test
	@DisplayName("rejects mutating request with session cookie and missing csrf")
	void rejectsMissingCsrf() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/cart/items");
		req.setCookies(new Cookie("shopstack_session", "s1"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		assertThat(res.getStatus()).isEqualTo(403);
	}

	@Test
	@DisplayName("allows mutating request with matching csrf token")
	void allowsMatchingCsrf() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/cart/items");
		req.setCookies(new Cookie("shopstack_session", "s1"), new Cookie("XSRF-TOKEN", "t1"));
		req.addHeader("X-XSRF-TOKEN", "t1");
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
	}

}
