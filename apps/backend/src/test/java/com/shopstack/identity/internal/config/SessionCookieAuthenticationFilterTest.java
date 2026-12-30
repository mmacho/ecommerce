package com.shopstack.identity.internal.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.identity.internal.application.bff.authenticate.AuthenticateBffSessionQuery;
import com.shopstack.identity.internal.application.bff.authenticate.AuthenticateBffSessionQueryHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
@DisplayName("SessionCookieAuthenticationFilter")
class SessionCookieAuthenticationFilterTest {

	private final BffProperties props = new BffProperties(false, "", "", "", "", "", "shopstack_session", 28800, false);

	private final AuthenticateBffSessionQueryHandler authService = mock(AuthenticateBffSessionQueryHandler.class);

	private final SessionCookieAuthenticationFilter filter = new SessionCookieAuthenticationFilter(props, authService);

	@AfterEach
	void cleanup() {
		SecurityContextHolder.clearContext();
	}

	@Test
	@DisplayName("skips when no session cookie")
	void skipsWithoutCookie() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/orders");
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
		assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
	}

	@Test
	@DisplayName("skips BFF flow endpoints")
	void skipsBffFlowEndpoints() throws Exception {
		FilterChain chain = mock(FilterChain.class);
		MockHttpServletResponse res = new MockHttpServletResponse();
		MockHttpServletRequest login = new MockHttpServletRequest("GET", "/api/auth/login");
		login.setCookies(new Cookie("shopstack_session", "s1"));
		filter.doFilter(login, res, chain);
		MockHttpServletRequest callback = new MockHttpServletRequest("GET", "/api/auth/callback");
		callback.setCookies(new Cookie("shopstack_session", "s1"));
		filter.doFilter(callback, res, chain);
		MockHttpServletRequest logout = new MockHttpServletRequest("POST", "/api/auth/logout");
		logout.setCookies(new Cookie("shopstack_session", "s1"));
		filter.doFilter(logout, res, chain);

		verify(chain).doFilter(login, res);
		verify(chain).doFilter(callback, res);
		verify(chain).doFilter(logout, res);
		assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
	}

	@Test
	@DisplayName("authenticates /api/auth/me with session cookie")
	void authenticatesMeEndpoint() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/auth/me");
		req.setCookies(new Cookie("shopstack_session", "s1"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);
		Jwt jwt = new Jwt("t", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "none"),
				Map.of("sub", "u1"));
		JwtAuthenticationToken auth = new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")),
				"u1");
		when(authService.handle(new AuthenticateBffSessionQuery("s1"))).thenReturn(Optional.of(auth));

		filter.doFilter(req, res, chain);

		assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(auth);
	}

	@Test
	@DisplayName("skips non api paths")
	void skipsNonApi() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/actuator/health");
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
	}

	@Test
	@DisplayName("skips bearer requests")
	void skipsBearer() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/orders");
		req.addHeader("Authorization", "Bearer token");
		req.setCookies(new Cookie("shopstack_session", "s1"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);

		filter.doFilter(req, res, chain);

		verify(chain).doFilter(req, res);
	}

	@Test
	@DisplayName("authenticates when session cookie is valid")
	void authenticates() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/orders");
		req.setCookies(new Cookie("shopstack_session", "s1"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);
		Jwt jwt = new Jwt("t", Instant.now(), Instant.now().plusSeconds(60), Map.of("alg", "none"),
				Map.of("sub", "u1"));
		JwtAuthenticationToken auth = new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority("ROLE_USER")),
				"u1");
		when(authService.handle(new AuthenticateBffSessionQuery("s1"))).thenReturn(Optional.of(auth));

		filter.doFilter(req, res, chain);

		assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(auth);
	}

	@Test
	@DisplayName("leaves context empty when session not found")
	void noAuthWhenMissing() throws Exception {
		MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/orders");
		req.setCookies(new Cookie("shopstack_session", "missing"));
		MockHttpServletResponse res = new MockHttpServletResponse();
		FilterChain chain = mock(FilterChain.class);
		when(authService.handle(new AuthenticateBffSessionQuery("missing"))).thenReturn(Optional.empty());

		filter.doFilter(req, res, chain);

		assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
		verify(chain).doFilter(req, res);
	}

}
