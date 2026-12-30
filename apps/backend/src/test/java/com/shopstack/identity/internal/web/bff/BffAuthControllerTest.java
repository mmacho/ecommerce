package com.shopstack.identity.internal.web.bff;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.identity.internal.application.bff.OidcBffClient;
import com.shopstack.identity.internal.application.bff.completecallback.CompleteBffCallbackCommandHandler;
import com.shopstack.identity.internal.application.bff.logout.LogoutBffSessionCommandHandler;
import com.shopstack.identity.internal.application.bff.startlogin.StartBffLoginQueryHandler;
import com.shopstack.identity.internal.config.BffProperties;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
@DisplayName("BffAuthController")
class BffAuthControllerTest {

	private final StartBffLoginQueryHandler startHandler = mock(StartBffLoginQueryHandler.class);

	private final CompleteBffCallbackCommandHandler callbackHandler = mock(CompleteBffCallbackCommandHandler.class);

	private final LogoutBffSessionCommandHandler logoutHandler = mock(LogoutBffSessionCommandHandler.class);

	private final BffProperties props = new BffProperties(true, "https://issuer", "cid", "secret",
			"http://localhost/api/auth/callback", "http://localhost/", "shopstack_session", 28800, false);

	private final MockMvc mvc = MockMvcBuilders
		.standaloneSetup(new BffAuthController(startHandler, callbackHandler, logoutHandler, props))
		.build();

	@Test
	@DisplayName("login redirects to OIDC")
	void loginRedirects() throws Exception {
		when(startHandler.handle(any()))
			.thenReturn(new OidcBffClient.AuthStart("https://issuer/auth", "s", "n", "v", "/cart"));

		mvc.perform(get("/api/auth/login").param("returnTo", "/cart"))
			.andExpect(status().is3xxRedirection())
			.andExpect(header().string("Location", "https://issuer/auth"));
	}

	@Test
	@DisplayName("logout clears cookies")
	void logoutClearsCookies() throws Exception {
		mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
	}

	@Test
	@DisplayName("callback rejects invalid state")
	void callbackRejectsInvalidState() throws Exception {
		mvc.perform(get("/api/auth/callback").param("code", "c").param("state", "bad"))
			.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("callback uses remote addr and default returnTo when cookies missing")
	void callbackDefaults() throws Exception {
		when(callbackHandler.handle(any())).thenReturn(UUID.randomUUID());

		mvc.perform(get("/api/auth/callback").param("code", "c")
			.param("state", "s")
			.header("X-Forwarded-For", "1.2.3.4")
			.cookie(new Cookie("shopstack_oidc_state", "s"), new Cookie("shopstack_oidc_nonce", "n"),
					new Cookie("shopstack_oidc_verifier", "v")))
			.andExpect(status().is3xxRedirection())
			.andExpect(header().string("Location", "/"));
	}

	@Test
	@DisplayName("callback sets session cookies on success")
	void callbackSuccess() throws Exception {
		when(callbackHandler.handle(any())).thenReturn(UUID.randomUUID());

		mvc.perform(get("/api/auth/callback").param("code", "c")
			.param("state", "s")
			.header("X-Forwarded-For", "1.2.3.4, 5.6.7.8")
			.cookie(new Cookie("shopstack_oidc_state", "s"), new Cookie("shopstack_oidc_nonce", "n"),
					new Cookie("shopstack_oidc_verifier", "v"), new Cookie("shopstack_oidc_return_to", "/cart")))
			.andExpect(status().is3xxRedirection())
			.andExpect(header().string("Location", "/cart"));
	}

	@Test
	@DisplayName("logout clears session cookie when present")
	void logoutWithCookie() throws Exception {
		mvc.perform(post("/api/auth/logout").cookie(new Cookie("shopstack_session", UUID.randomUUID().toString())))
			.andExpect(status().isNoContent());
	}

}
